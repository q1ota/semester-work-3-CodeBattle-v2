package com.codebattle.controller;

import com.codebattle.entity.Lobby;
import com.codebattle.entity.enums.LobbyStatus;
import com.codebattle.repository.MatchRepository;
import com.codebattle.service.LobbyService;
import com.codebattle.service.MatchService;
import com.codebattle.service.TaskService;
import com.codebattle.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/lobby")
@RequiredArgsConstructor
public class LobbyController {

    private final LobbyService lobbyService;
    private final MatchService matchService;
    private final TaskService taskService;
    private final UserService userService;
    private final MatchRepository matchRepository;

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("tasks", taskService.findAllWithTests());
        return "lobby/create";
    }

    @PostMapping("/create")
    public String create(@RequestParam Long taskId,
                         @RequestParam Integer timeLimit,
                         @RequestParam(defaultValue = "false") boolean soloMode,
                         @AuthenticationPrincipal UserDetails principal,
                         Model model) {
        try {
            Lobby lobby = lobbyService.create(principal.getUsername(), taskId, timeLimit);
            if (soloMode) {
                var match = matchService.startMatch(lobby.getId());
                return "redirect:/match/" + match.getId() + "/arena";
            }
            return "redirect:/lobby/" + lobby.getId();
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("tasks", taskService.findAllWithTests());
            return "lobby/create";
        }
    }

    @GetMapping("/join")
    public String joinForm() {
        return "lobby/join";
    }

    @PostMapping("/join")
    public String join(@RequestParam String inviteCode,
                       @AuthenticationPrincipal UserDetails principal,
                       Model model) {
        try {
            Lobby lobby = lobbyService.join(principal.getUsername(), inviteCode);
            if (lobby.getStatus() == LobbyStatus.STARTED) {
                var match = matchRepository.findByLobby(lobby);
                if (match.isPresent()) {
                    return "redirect:/match/" + match.get().getId() + "/arena";
                }
            }
            return "redirect:/lobby/" + lobby.getId();
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "lobby/join";
        }
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id,
                       @AuthenticationPrincipal UserDetails principal,
                       Model model) {
        Lobby lobby = lobbyService.findById(id);

        if (lobby.getStatus() == LobbyStatus.STARTED) {
            var match = matchRepository.findByLobby(lobby);
            if (match.isPresent()) {
                return "redirect:/match/" + match.get().getId() + "/arena";
            }
        }

        var currentUser = userService.findByUsername(principal.getUsername());
        String ownerUsername = lobby.getCreatedBy() != null ? lobby.getCreatedBy().getUsername() : null;
        boolean isOwner = ownerUsername != null && ownerUsername.equals(currentUser.getUsername());

        model.addAttribute("lobby", lobby);
        model.addAttribute("participants", lobbyService.getParticipants(id));
        model.addAttribute("ownerUsername", ownerUsername);
        model.addAttribute("isOwner", isOwner);
        model.addAttribute("taskTitle", lobby.getTask() != null ? lobby.getTask().getTitle() : "-");
        model.addAttribute("durationMinutes", lobby.getSelectedTime());
        return "lobby/view";
    }

    @PostMapping("/leave")
    public String leave(@RequestParam Long lobbyId,
                        @AuthenticationPrincipal UserDetails principal) {
        lobbyService.leave(lobbyId, principal.getUsername());
        return "redirect:/dashboard";
    }
}
