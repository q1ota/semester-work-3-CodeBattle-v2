package com.codebattle.repository;

import com.codebattle.entity.Match;
import com.codebattle.entity.MatchParticipant;
import com.codebattle.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MatchParticipantRepository extends JpaRepository<MatchParticipant, Long> {
    Optional<MatchParticipant> findByMatchAndUser(Match match, User user);
    List<MatchParticipant> findByMatch(Match match);
}
