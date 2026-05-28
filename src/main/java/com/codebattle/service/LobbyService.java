package com.codebattle.service;

import com.codebattle.entity.Lobby;
import com.codebattle.entity.LobbyParticipant;
import com.codebattle.entity.Task;
import com.codebattle.entity.User;
import com.codebattle.entity.enums.LobbyStatus;
import com.codebattle.exception.NotFoundException;
import com.codebattle.repository.LobbyParticipantRepository;
import com.codebattle.repository.LobbyRepository;
import com.codebattle.repository.TaskRepository;
import com.codebattle.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Transactional
public class LobbyService {

    private final LobbyRepository lobbyRepo;
    private final LobbyParticipantRepository participantRepo;
    private final UserRepository userRepo;
    private final TaskRepository taskRepo;
    private final SimpMessagingTemplate messaging;

    public Lobby create(String username, Long taskId, Integer timeLimit) {
        User user = getUser(username);
        Task task = taskRepo.findById(taskId)
            .orElseThrow(() -> new NotFoundException("Задача не найдена"));

        Lobby lobby = Lobby.builder()
            .inviteCode(generateCode())
            .task(task)
            .createdBy(user)
            .selectedDifficulty(task.getDifficulty())
            .selectedTime(timeLimit)
            .build();
        lobby = lobbyRepo.save(lobby);

        participantRepo.save(LobbyParticipant.builder()
            .lobby(lobby).user(user).build());

        return lobby;
    }

    public Lobby join(String username, String inviteCode) {
        User user = getUser(username);
        Lobby lobby = lobbyRepo.findByInviteCode(inviteCode.toUpperCase())
            .orElseThrow(() -> new NotFoundException("Лобби с таким кодом не найдено"));

        if (lobby.getStatus() != LobbyStatus.WAITING) {
            throw new IllegalArgumentException("Лобби уже не принимает участников");
        }
        if (!participantRepo.existsByLobbyAndUser(lobby, user)) {
            participantRepo.save(LobbyParticipant.builder()
                .lobby(lobby).user(user).build());
            broadcastParticipants(lobby);
        }
        return lobby;
    }

    public void leave(Long lobbyId, String username) {
        User user = getUser(username);
        Lobby lobby = lobbyRepo.findById(lobbyId)
            .orElseThrow(() -> new NotFoundException("Лобби не найдено"));
        participantRepo.findByLobbyAndUser(lobby, user)
            .ifPresent(p -> {
                participantRepo.delete(p);
                broadcastParticipants(lobby);
            });
    }

    public void broadcastMatchStarted(Long lobbyId, Long matchId) {
        messaging.convertAndSend("/topic/lobby/" + lobbyId, Map.of(
            "type", "STARTED",
            "matchId", matchId
        ));
    }

    @Transactional(readOnly = true)
    public Lobby findById(Long id) {
        return lobbyRepo.findById(id)
            .orElseThrow(() -> new NotFoundException("Лобби не найдено"));
    }

    @Transactional(readOnly = true)
    public List<LobbyParticipant> getParticipants(Long lobbyId) {
        Lobby lobby = lobbyRepo.findById(lobbyId)
            .orElseThrow(() -> new NotFoundException("Лобби не найдено"));
        return participantRepo.findByLobby(lobby);
    }

    private void broadcastParticipants(Lobby lobby) {
        var names = participantRepo.findByLobby(lobby).stream()
            .map(p -> p.getUser().getUsername())
            .toList();
        messaging.convertAndSend("/topic/lobby/" + lobby.getId(), Map.of(
            "type", "UPDATE",
            "participants", names
        ));
    }

    private User getUser(String username) {
        return userRepo.findByUsername(username)
            .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    private String generateCode() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        var sb = new StringBuilder();
        var rng = new Random();
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(rng.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
