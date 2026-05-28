package com.codebattle.repository;

import com.codebattle.entity.Lobby;
import com.codebattle.entity.Match;
import com.codebattle.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, Long> {

    Optional<Match> findByLobby(Lobby lobby);

    @Query("SELECT m FROM Match m WHERE EXISTS " +
           "(SELECT p FROM MatchParticipant p WHERE p.match = m AND p.user = :user) " +
           "ORDER BY m.startedAt DESC")
    List<Match> findMatchesByUser(@Param("user") User user);
}
