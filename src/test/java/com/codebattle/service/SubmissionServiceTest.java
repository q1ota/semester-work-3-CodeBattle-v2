package com.codebattle.service;

import com.codebattle.entity.*;
import com.codebattle.entity.enums.MatchStatus;
import com.codebattle.exception.NotFoundException;
import com.codebattle.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubmissionServiceTest {

    @Mock SubmissionRepository submissionRepo;
    @Mock MatchParticipantRepository matchParticipantRepo;
    @Mock MatchRepository matchRepo;
    @Mock UserRepository userRepo;
    @Mock SimpMessagingTemplate messaging;
    @Mock DockerCodeRunner runner;
    @InjectMocks SubmissionService submissionService;

    private Match makeMatch(MatchStatus status) {
        TestCase tc = TestCase.builder().id(1L).input("1 2").expectedOutput("3").hidden(false).build();
        Task task = Task.builder().id(1L).title("Sum").timeLimit(3).memoryLimit(256)
            .testCases(new java.util.ArrayList<>(List.of(tc))).build();
        tc.setTask(task);
        return Match.builder().id(1L).task(task).status(status).build();
    }

    private User makeUser() {
        return User.builder().id(1L).username("alice").wins(0).rating(1000).losses(0).build();
    }

    @Test
    void run_success_returnsStdout() throws Exception {
        Match match = makeMatch(MatchStatus.IN_PROGRESS);
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        var result = new DockerCodeRunner.RunResult("3", "", 0, false);
        when(runner.run(any(), any(), anyInt(), anyInt())).thenReturn(result);

        Map<String, Object> out = submissionService.run(1L, "code");

        assertThat(out.get("stdout")).isEqualTo("3");
        assertThat(out.get("stderr")).isEqualTo("");
    }

    @Test
    void run_compilationError_returnsErrorMessage() throws Exception {
        Match match = makeMatch(MatchStatus.IN_PROGRESS);
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        var result = new DockerCodeRunner.RunResult("", "cannot find symbol", 2, false);
        when(runner.run(any(), any(), anyInt(), anyInt())).thenReturn(result);

        Map<String, Object> out = submissionService.run(1L, "bad code");

        assertThat(out.get("stderr").toString()).contains("Ошибка компиляции");
    }

    @Test
    void run_timeLimitExceeded_returnsMessage() throws Exception {
        Match match = makeMatch(MatchStatus.IN_PROGRESS);
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        var result = new DockerCodeRunner.RunResult("", "", 124, true);
        when(runner.run(any(), any(), anyInt(), anyInt())).thenReturn(result);

        Map<String, Object> out = submissionService.run(1L, "code");

        assertThat(out.get("stderr").toString()).contains("лимит времени");
    }

    @Test
    void run_matchNotFound_throws() {
        when(matchRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> submissionService.run(99L, "code"))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void submit_accepted_setsWinnerAndBroadcasts() throws Exception {
        Match match = makeMatch(MatchStatus.IN_PROGRESS);
        User user = makeUser();
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user));
        var result = new DockerCodeRunner.RunResult("3", "", 0, false);
        when(runner.run(any(), any(), anyInt(), anyInt())).thenReturn(result);

        MatchParticipant mp = MatchParticipant.builder().match(match).user(user)
            .solved(false).surrendered(false).score(0).build();
        when(matchParticipantRepo.findByMatchAndUser(match, user)).thenReturn(Optional.of(mp));
        when(matchParticipantRepo.findByMatch(match)).thenReturn(List.of(mp));
        when(submissionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> out = submissionService.submit(1L, "code", "JAVA", "alice");

        assertThat(out.get("status")).isEqualTo("ACCEPTED");
        assertThat(match.getWinner()).isEqualTo(user);
        assertThat(user.getWins()).isEqualTo(1);
        verify(messaging, atLeastOnce()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void submit_wrongAnswer_returnsWrongAnswer() throws Exception {
        Match match = makeMatch(MatchStatus.IN_PROGRESS);
        User user = makeUser();
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user));
        var result = new DockerCodeRunner.RunResult("999", "", 0, false);
        when(runner.run(any(), any(), anyInt(), anyInt())).thenReturn(result);
        when(submissionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> out = submissionService.submit(1L, "code", "JAVA", "alice");

        assertThat(out.get("status")).isEqualTo("WRONG_ANSWER");
        assertThat(out.get("passedTests")).isEqualTo(0);
        assertThat(match.getWinner()).isNull();
    }

    @Test
    void submit_matchNotInProgress_returnsError() {
        Match match = makeMatch(MatchStatus.FINISHED);
        User user = makeUser();
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user));

        Map<String, Object> out = submissionService.submit(1L, "code", "JAVA", "alice");

        assertThat(out.get("status")).isEqualTo("ERROR");
    }

    @Test
    void submit_compilationError_returnsStatus() throws Exception {
        Match match = makeMatch(MatchStatus.IN_PROGRESS);
        User user = makeUser();
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user));
        var result = new DockerCodeRunner.RunResult("", "error", 2, false);
        when(runner.run(any(), any(), anyInt(), anyInt())).thenReturn(result);
        when(submissionRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> out = submissionService.submit(1L, "bad", "JAVA", "alice");

        assertThat(out.get("status")).isEqualTo("COMPILATION_ERROR");
    }
}
