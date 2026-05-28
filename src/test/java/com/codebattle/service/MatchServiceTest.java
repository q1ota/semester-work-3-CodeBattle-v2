package com.codebattle.service;

import com.codebattle.entity.*;
import com.codebattle.entity.enums.LobbyStatus;
import com.codebattle.entity.enums.MatchStatus;
import com.codebattle.exception.NotFoundException;
import com.codebattle.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock MatchRepository matchRepo;
    @Mock MatchParticipantRepository matchParticipantRepo;
    @Mock LobbyRepository lobbyRepo;
    @Mock LobbyParticipantRepository lobbyParticipantRepo;
    @Mock UserRepository userRepo;
    @Mock LobbyService lobbyService;
    @Mock SimpMessagingTemplate messaging;
    @InjectMocks MatchService matchService;

    private User makeUser(Long id, String name) {
        return User.builder().id(id).username(name).wins(0).rating(1000).losses(0).build();
    }

    @Test
    void startMatch_success_createsMatchAndParticipants() {
        User owner = makeUser(1L, "alice");
        Task task = Task.builder().id(10L).title("Sum").build();
        Lobby lobby = Lobby.builder().id(1L).status(LobbyStatus.WAITING).task(task)
            .createdBy(owner).selectedTime(30).build();
        LobbyParticipant lp = LobbyParticipant.builder().lobby(lobby).user(owner).build();

        when(lobbyRepo.findById(1L)).thenReturn(Optional.of(lobby));
        when(lobbyParticipantRepo.findByLobby(lobby)).thenReturn(List.of(lp));
        Match savedMatch = Match.builder().id(5L).lobby(lobby).task(task)
            .status(MatchStatus.IN_PROGRESS).startedAt(LocalDateTime.now()).build();
        when(matchRepo.save(any(Match.class))).thenReturn(savedMatch);

        Match result = matchService.startMatch(1L);

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getStatus()).isEqualTo(MatchStatus.IN_PROGRESS);
        verify(matchParticipantRepo).save(any(MatchParticipant.class));
        verify(lobbyService).broadcastMatchStarted(1L, 5L);
    }

    @Test
    void startMatch_alreadyStarted_throws() {
        Lobby lobby = Lobby.builder().id(1L).status(LobbyStatus.STARTED).task(Task.builder().id(1L).build()).build();
        when(lobbyRepo.findById(1L)).thenReturn(Optional.of(lobby));

        assertThatThrownBy(() -> matchService.startMatch(1L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("уже начат");
    }

    @Test
    void startMatch_noTask_throws() {
        Lobby lobby = Lobby.builder().id(1L).status(LobbyStatus.WAITING).task(null).build();
        when(lobbyRepo.findById(1L)).thenReturn(Optional.of(lobby));

        assertThatThrownBy(() -> matchService.startMatch(1L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("задача");
    }

    @Test
    void timeoutMatch_inProgress_finishesAndBroadcasts() {
        Match match = Match.builder().id(1L).status(MatchStatus.IN_PROGRESS).build();
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));

        matchService.timeoutMatch(1L);

        assertThat(match.getStatus()).isEqualTo(MatchStatus.FINISHED);
        assertThat(match.getEndedAt()).isNotNull();
        verify(messaging).convertAndSend(eq("/topic/match/1"), any(Object.class));
    }

    @Test
    void timeoutMatch_alreadyFinished_doesNothing() {
        Match match = Match.builder().id(1L).status(MatchStatus.FINISHED).build();
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));

        matchService.timeoutMatch(1L);

        verify(messaging, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void surrender_allDone_closesMatchAndBroadcasts() {
        User user = makeUser(1L, "alice");
        Match match = Match.builder().id(1L).status(MatchStatus.IN_PROGRESS).build();
        MatchParticipant mp = MatchParticipant.builder().match(match).user(user)
            .surrendered(false).solved(false).build();

        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user));
        when(matchParticipantRepo.findByMatchAndUser(match, user)).thenReturn(Optional.of(mp));
        // After surrender, the only participant is surrendered
        MatchParticipant mpSurrendered = MatchParticipant.builder().match(match).user(user)
            .surrendered(true).solved(false).build();
        when(matchParticipantRepo.findByMatch(match)).thenReturn(List.of(mpSurrendered));
        when(matchRepo.save(match)).thenReturn(match);

        matchService.surrender(1L, "alice");

        assertThat(match.getStatus()).isEqualTo(MatchStatus.CANCELLED);
        verify(messaging).convertAndSend(eq("/topic/match/1"), any(Object.class));
    }

    @Test
    void surrender_notAllDone_matchStaysOpen() {
        User user1 = makeUser(1L, "alice");
        User user2 = makeUser(2L, "bob");
        Match match = Match.builder().id(1L).status(MatchStatus.IN_PROGRESS).build();
        MatchParticipant mp1 = MatchParticipant.builder().user(user1).surrendered(false).solved(false).build();
        MatchParticipant mp2 = MatchParticipant.builder().user(user2).surrendered(false).solved(false).build();

        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user1));
        when(matchParticipantRepo.findByMatchAndUser(match, user1)).thenReturn(Optional.of(mp1));
        when(matchParticipantRepo.findByMatch(match)).thenReturn(List.of(mp1, mp2));

        matchService.surrender(1L, "alice");

        assertThat(match.getStatus()).isEqualTo(MatchStatus.IN_PROGRESS);
        verify(messaging, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void findById_missing_throws() {
        when(matchRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> matchService.findById(99L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void getParticipants_returnsList() {
        User user = makeUser(1L, "alice");
        Match match = Match.builder().id(1L).status(MatchStatus.IN_PROGRESS).build();
        MatchParticipant mp = MatchParticipant.builder().match(match).user(user).build();
        when(matchRepo.findById(1L)).thenReturn(Optional.of(match));
        when(matchParticipantRepo.findByMatch(match)).thenReturn(List.of(mp));

        var result = matchService.getParticipants(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUser().getUsername()).isEqualTo("alice");
    }
}
