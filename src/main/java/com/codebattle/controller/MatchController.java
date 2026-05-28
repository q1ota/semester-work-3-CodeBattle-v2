package com.codebattle.controller;

import com.codebattle.entity.Match;
import com.codebattle.entity.TestCase;
import com.codebattle.entity.enums.MatchStatus;
import com.codebattle.service.LobbyService;
import com.codebattle.service.MatchService;
import com.codebattle.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;
    private final LobbyService lobbyService;
    private final UserService userService;

    @PostMapping("/match/start")
    public String startMatch(@RequestParam Long lobbyId,
                             @AuthenticationPrincipal UserDetails principal,
                             RedirectAttributes ra) {
        var lobby = lobbyService.findById(lobbyId);
        var currentUser = userService.findByUsername(principal.getUsername());

        if (lobby.getCreatedBy() == null || !lobby.getCreatedBy().getId().equals(currentUser.getId())) {
            ra.addFlashAttribute("error", "Только владелец лобби может начать матч");
            return "redirect:/lobby/" + lobbyId;
        }

        Match match = matchService.startMatch(lobbyId);
        return "redirect:/match/" + match.getId() + "/arena";
    }

    @GetMapping("/match/{id}/arena")
    public String arena(@PathVariable Long id,
                        @AuthenticationPrincipal UserDetails principal,
                        Model model) {
        Match match = matchService.findById(id);

        if (match.getStatus() != MatchStatus.IN_PROGRESS) {
            return "redirect:/match/" + id + "/result";
        }

        var currentUser = userService.findByUsername(principal.getUsername());
        boolean alreadySolved = matchService.getParticipants(id).stream()
            .anyMatch(p -> p.getUser().getId().equals(currentUser.getId()) && p.getSolved());
        if (alreadySolved) {
            return "redirect:/match/" + id + "/result";
        }

        var task = match.getTask();
        TestCase sample = task.getTestCases().stream()
            .filter(tc -> !tc.getHidden())
            .findFirst()
            .orElse(null);

        long totalSeconds = match.getLobby().getSelectedTime() * 60L;
        long elapsed = ChronoUnit.SECONDS.between(match.getStartedAt(), LocalDateTime.now());
        long secondsLeft = Math.max(0, totalSeconds - elapsed);

        model.addAttribute("match", match);
        model.addAttribute("task", task);
        model.addAttribute("sampleInput", sample != null ? sample.getInput() : "-");
        model.addAttribute("sampleOutput", sample != null ? sample.getExpectedOutput() : "-");
        model.addAttribute("secondsLeft", secondsLeft);
        return "match/arena";
    }

    @PostMapping("/match/{id}/timeout")
    @ResponseBody
    public void timeout(@PathVariable Long id) {
        matchService.timeoutMatch(id);
    }

    @PostMapping("/match/{id}/surrender")
    public String surrender(@PathVariable Long id,
                            @AuthenticationPrincipal UserDetails principal) {
        matchService.surrender(id, principal.getUsername());
        return "redirect:/match/" + id + "/result";
    }

    @GetMapping("/match/{id}/result")
    public String result(@PathVariable Long id, Model model) {
        Match match = matchService.findById(id);
        var participants = matchService.getParticipants(id);

        Map<Long, String> solvedTimes = new HashMap<>();
        if (match.getStartedAt() != null) {
            for (var p : participants) {
                if (p.getSolved() && p.getSolvedAt() != null) {
                    long secs = ChronoUnit.SECONDS.between(match.getStartedAt(), p.getSolvedAt());
                    solvedTimes.put(p.getId(), String.format("%02d:%02d", secs / 60, secs % 60));
                }
            }
        }

        model.addAttribute("match", match);
        model.addAttribute("participants", participants);
        model.addAttribute("winner", match.getWinner());
        model.addAttribute("solvedTimes", solvedTimes);
        return "match/result";
    }
}
