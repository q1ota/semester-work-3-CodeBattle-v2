package com.codebattle.service;

import com.codebattle.entity.*;
import com.codebattle.entity.enums.LobbyStatus;
import com.codebattle.exception.NotFoundException;
import com.codebattle.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LobbyServiceTest {

    @Mock LobbyRepository lobbyRepo;
    @Mock LobbyParticipantRepository participantRepo;
    @Mock UserRepository userRepo;
    @Mock TaskRepository taskRepo;
    @Mock SimpMessagingTemplate messaging;
    @InjectMocks LobbyService lobbyService;

    private User makeUser(Long id, String name) {
        return User.builder().id(id).username(name).build();
    }

    private Task makeTask(Long id) {
        return Task.builder().id(id).title("Task " + id).build();
    }

    @Test
    void create_success_returnsLobby() {
        User user = makeUser(1L, "alice");
        Task task = makeTask(10L);
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user));
        when(taskRepo.findById(10L)).thenReturn(Optional.of(task));
        Lobby savedLobby = Lobby.builder().id(5L).inviteCode("ABCD1234").task(task).createdBy(user).build();
        when(lobbyRepo.save(any(Lobby.class))).thenReturn(savedLobby);
        when(participantRepo.save(any(LobbyParticipant.class))).thenReturn(null);

        Lobby result = lobbyService.create("alice", 10L, 30);

        assertThat(result.getId()).isEqualTo(5L);
        verify(participantRepo).save(any(LobbyParticipant.class));
    }

    @Test
    void create_taskNotFound_throws() {
        User user = makeUser(1L, "alice");
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user));
        when(taskRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lobbyService.create("alice", 99L, 30))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void join_success_addsParticipant() {
        User user = makeUser(2L, "bob");
        Lobby lobby = Lobby.builder().id(1L).inviteCode("XYZ").status(LobbyStatus.WAITING).build();
        when(userRepo.findByUsername("bob")).thenReturn(Optional.of(user));
        when(lobbyRepo.findByInviteCode("XYZ")).thenReturn(Optional.of(lobby));
        when(participantRepo.existsByLobbyAndUser(lobby, user)).thenReturn(false);
        when(participantRepo.findByLobby(lobby)).thenReturn(List.of());

        Lobby result = lobbyService.join("bob", "xyz");

        assertThat(result.getId()).isEqualTo(1L);
        verify(participantRepo).save(any(LobbyParticipant.class));
    }

    @Test
    void join_alreadyStarted_throws() {
        User user = makeUser(2L, "bob");
        Lobby lobby = Lobby.builder().id(1L).inviteCode("XYZ").status(LobbyStatus.STARTED).build();
        when(userRepo.findByUsername("bob")).thenReturn(Optional.of(user));
        when(lobbyRepo.findByInviteCode("XYZ")).thenReturn(Optional.of(lobby));

        assertThatThrownBy(() -> lobbyService.join("bob", "xyz"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void join_alreadyInLobby_noExtraParticipant() {
        User user = makeUser(2L, "bob");
        Lobby lobby = Lobby.builder().id(1L).inviteCode("XYZ").status(LobbyStatus.WAITING).build();
        when(userRepo.findByUsername("bob")).thenReturn(Optional.of(user));
        when(lobbyRepo.findByInviteCode("XYZ")).thenReturn(Optional.of(lobby));
        when(participantRepo.existsByLobbyAndUser(lobby, user)).thenReturn(true);

        lobbyService.join("bob", "xyz");

        verify(participantRepo, never()).save(any(LobbyParticipant.class));
    }

    @Test
    void leave_existingParticipant_deletesAndBroadcasts() {
        User user = makeUser(1L, "alice");
        Lobby lobby = Lobby.builder().id(1L).inviteCode("XYZ").build();
        LobbyParticipant lp = LobbyParticipant.builder().lobby(lobby).user(user).build();
        when(userRepo.findByUsername("alice")).thenReturn(Optional.of(user));
        when(lobbyRepo.findById(1L)).thenReturn(Optional.of(lobby));
        when(participantRepo.findByLobbyAndUser(lobby, user)).thenReturn(Optional.of(lp));
        when(participantRepo.findByLobby(lobby)).thenReturn(List.of());

        lobbyService.leave(1L, "alice");

        verify(participantRepo).delete(lp);
    }

    @Test
    void findById_missing_throws() {
        when(lobbyRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lobbyService.findById(99L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void broadcastMatchStarted_sendsMessage() {
        lobbyService.broadcastMatchStarted(1L, 42L);

        verify(messaging).convertAndSend(eq("/topic/lobby/1"), any(Object.class));
    }

    @Test
    void getParticipants_returnsList() {
        User user = makeUser(1L, "alice");
        Lobby lobby = Lobby.builder().id(1L).inviteCode("XYZ").build();
        LobbyParticipant lp = LobbyParticipant.builder().lobby(lobby).user(user).build();
        when(lobbyRepo.findById(1L)).thenReturn(Optional.of(lobby));
        when(participantRepo.findByLobby(lobby)).thenReturn(List.of(lp));

        var result = lobbyService.getParticipants(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUser().getUsername()).isEqualTo("alice");
    }

    @Test
    void getParticipants_lobbyNotFound_throws() {
        when(lobbyRepo.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lobbyService.getParticipants(99L))
            .isInstanceOf(NotFoundException.class);
    }
}
