package com.codebattle.service;

import com.codebattle.entity.*;
import com.codebattle.entity.enums.LobbyStatus;
import com.codebattle.entity.enums.MatchStatus;
import com.codebattle.entity.enums.SubmissionStatus;
import com.codebattle.exception.NotFoundException;
import com.codebattle.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SubmissionService {

    private final SubmissionRepository submissionRepo;
    private final MatchParticipantRepository matchParticipantRepo;
    private final MatchRepository matchRepo;
    private final UserRepository userRepo;
    private final LobbyRepository lobbyRepo;
    private final SimpMessagingTemplate messaging;
    private final DockerCodeRunner runner;

    public Map<String, Object> run(Long matchId, String code) {
        Match match = matchRepo.findById(matchId)
            .orElseThrow(() -> new NotFoundException("Матч не найден"));

        TestCase sample = match.getTask().getTestCases().stream()
            .filter(tc -> !tc.getHidden())
            .findFirst()
            .orElse(null);

        String input = sample != null ? sample.getInput() : "";

        try {
            var result = runner.run(code, input,
                match.getTask().getTimeLimit(),
                match.getTask().getMemoryLimit());

            if (result.isCompilationError()) {
                return Map.of("stdout", "", "stderr", "Ошибка компиляции:\n" + result.stderr());
            }
            if (result.isTimedOut()) {
                return Map.of("stdout", "", "stderr", "Превышен лимит времени");
            }
            if (result.isRuntimeError()) {
                return Map.of("stdout", "", "stderr", "Ошибка выполнения:\n" + result.stderr());
            }
            return Map.of("stdout", result.stdout(), "stderr", result.stderr());

        } catch (Exception e) {
            log.error("Ошибка при запуске кода", e);
            return Map.of("stdout", "", "stderr", "Внутренняя ошибка сервера: " + e.getMessage());
        }
    }

    public Map<String, Object> submit(Long matchId, String code, String language, String username) {
        Match match = matchRepo.findById(matchId)
            .orElseThrow(() -> new NotFoundException("Матч не найден"));
        User user = userRepo.findByUsername(username)
            .orElseThrow(() -> new NotFoundException("Пользователь не найден"));

        if (match.getStatus() != MatchStatus.IN_PROGRESS) {
            return Map.of("error", "Матч уже завершён", "status", "ERROR");
        }

        List<TestCase> testCases = match.getTask().getTestCases();
        int total = testCases.size();
        int passed = 0;
        String status = "ACCEPTED";
        String lastStdout = "";
        String lastStderr = "";

        for (TestCase tc : testCases) {
            try {
                var result = runner.run(code, tc.getInput(),
                    match.getTask().getTimeLimit(),
                    match.getTask().getMemoryLimit());

                if (result.isCompilationError()) { status = "COMPILATION_ERROR"; lastStderr = result.stderr(); break; }
                if (result.isTimedOut())          { status = "TIME_LIMIT_EXCEEDED"; break; }
                if (result.isRuntimeError())      { status = "RUNTIME_ERROR"; lastStderr = result.stderr(); break; }

                lastStdout = result.stdout();
                if (result.stdout().equals(tc.getExpectedOutput().trim())) {
                    passed++;
                } else {
                    status = "WRONG_ANSWER";
                    break;
                }
            } catch (Exception e) {
                log.error("Ошибка при проверке теста", e);
                status = "RUNTIME_ERROR";
                lastStderr = e.getMessage();
                break;
            }
        }

        Submission sub = Submission.builder()
            .match(match).user(user).code(code).language(language)
            .status(SubmissionStatus.valueOf(status))
            .build();
        sub.setExecutionResult(ExecutionResult.builder()
            .submission(sub).passedTests(passed).totalTests(total)
            .stdout(lastStdout).stderr(lastStderr).runtimeMs(0)
            .build());
        submissionRepo.save(sub);

        if (!"ACCEPTED".equals(status)) {
            Map<String, Object> response = new HashMap<>();
            response.put("status", status);
            response.put("passedTests", passed);
            response.put("totalTests", total);
            response.put("stderr", lastStderr);
            return response;
        }

        matchParticipantRepo.findByMatchAndUser(match, user).ifPresent(p -> {
            p.setSolved(true);
            p.setScore(50);
            p.setSolvedAt(LocalDateTime.now());
            matchParticipantRepo.save(p);
        });

        if (match.getWinner() == null) {
            match.setWinner(user);
            user.setWins(user.getWins() + 1);
            user.setRating(user.getRating() + 50);
            userRepo.save(user);
            matchRepo.save(match);
        }

        messaging.convertAndSend("/topic/match/" + matchId, Map.of(
            "type", "PARTICIPANT_UPDATE",
            "username", user.getUsername()
        ));

        var all = matchParticipantRepo.findByMatch(match);
        if (all.stream().allMatch(p -> p.getSolved() || p.getSurrendered())) {
            match.setStatus(MatchStatus.FINISHED);
            match.setEndedAt(LocalDateTime.now());
            matchRepo.save(match);
            if (match.getLobby() != null) {
                match.getLobby().setStatus(LobbyStatus.CANCELLED);
                lobbyRepo.save(match.getLobby());
            }
            messaging.convertAndSend("/topic/match/" + matchId, Map.of(
                "type", "FINISHED",
                "matchId", matchId
            ));
        }

        return Map.of("status", "ACCEPTED", "passedTests", passed, "totalTests", total);
    }
}
