package com.codebattle.service;

import com.codebattle.entity.*;
import com.codebattle.entity.enums.LobbyStatus;
import com.codebattle.entity.enums.MatchStatus;
import com.codebattle.exception.NotFoundException;
import com.codebattle.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class MatchService {

    private final MatchRepository matchRepo;
    private final MatchParticipantRepository matchParticipantRepo;
    private final LobbyRepository lobbyRepo;
    private final LobbyParticipantRepository lobbyParticipantRepo;
    private final UserRepository userRepo;
    private final LobbyService lobbyService;
    private final SimpMessagingTemplate messaging;

    public Match startMatch(Long lobbyId) {
        Lobby lobby = lobbyRepo.findById(lobbyId)
            .orElseThrow(() -> new NotFoundException("Лобби не найдено"));

        if (lobby.getStatus() != LobbyStatus.WAITING) {
            throw new IllegalArgumentException("Матч уже начат");
        }
        if (lobby.getTask() == null) {
            throw new IllegalArgumentException("В лобби не выбрана задача");
        }

        lobby.setStatus(LobbyStatus.STARTED);
        lobbyRepo.save(lobby);

        Match match = Match.builder()
            .lobby(lobby)
            .task(lobby.getTask())
            .startedAt(LocalDateTime.now())
            .status(MatchStatus.IN_PROGRESS)
            .build();
        match = matchRepo.save(match);

        for (LobbyParticipant lp : lobbyParticipantRepo.findByLobby(lobby)) {
            matchParticipantRepo.save(MatchParticipant.builder()
                .match(match)
                .user(lp.getUser())
                .build());
        }

        lobbyService.broadcastMatchStarted(lobbyId, match.getId());
        return match;
    }

    public void surrender(Long matchId, String username) {
        Match match = findById(matchId);
        User user = userRepo.findByUsername(username)
            .orElseThrow(() -> new NotFoundException("Пользователь не найден"));

        matchParticipantRepo.findByMatchAndUser(match, user).ifPresent(p -> {
            p.setSurrendered(true);
            matchParticipantRepo.save(p);
        });

        List<MatchParticipant> all = matchParticipantRepo.findByMatch(match);
        if (all.stream().allMatch(p -> p.getSolved() || p.getSurrendered())
                && match.getStatus() == MatchStatus.IN_PROGRESS) {
            match.setStatus(MatchStatus.CANCELLED);
            match.setEndedAt(LocalDateTime.now());
            matchRepo.save(match);
            if (match.getLobby() != null) {
                match.getLobby().setStatus(LobbyStatus.CANCELLED);
                lobbyRepo.save(match.getLobby());
            }
            messaging.convertAndSend("/topic/match/" + matchId, Map.of("type", "FINISHED", "matchId", matchId));
        }
    }

    public void timeoutMatch(Long matchId) {
        Match match = findById(matchId);
        if (match.getStatus() != MatchStatus.IN_PROGRESS) return;

        match.setStatus(MatchStatus.FINISHED);
        match.setEndedAt(LocalDateTime.now());
        matchRepo.save(match);
        if (match.getLobby() != null) {
            match.getLobby().setStatus(LobbyStatus.CANCELLED);
            lobbyRepo.save(match.getLobby());
        }

        messaging.convertAndSend("/topic/match/" + matchId, Map.of("type", "FINISHED", "matchId", matchId));
    }

    @Transactional(readOnly = true)
    public Match findById(Long id) {
        return matchRepo.findById(id)
            .orElseThrow(() -> new NotFoundException("Матч не найден"));
    }

    @Transactional(readOnly = true)
    public List<MatchParticipant> getParticipants(Long matchId) {
        Match match = findById(matchId);
        return matchParticipantRepo.findByMatch(match);
    }
}
