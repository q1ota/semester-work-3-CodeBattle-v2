package com.codebattle.repository;

import com.codebattle.entity.Lobby;
import com.codebattle.entity.enums.LobbyStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LobbyRepository extends JpaRepository<Lobby, Long> {

    Optional<Lobby> findByInviteCode(String inviteCode);

    List<Lobby> findByStatus(LobbyStatus status);
}
