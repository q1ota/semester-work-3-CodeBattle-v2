package com.codebattle.repository;

import com.codebattle.entity.Lobby;
import com.codebattle.entity.LobbyParticipant;
import com.codebattle.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LobbyParticipantRepository extends JpaRepository<LobbyParticipant, Long> {
    Optional<LobbyParticipant> findByLobbyAndUser(Lobby lobby, User user);
    boolean existsByLobbyAndUser(Lobby lobby, User user);
    List<LobbyParticipant> findByLobby(Lobby lobby);
}
