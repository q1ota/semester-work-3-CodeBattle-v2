package com.codebattle.repository;

import com.codebattle.entity.Match;
import com.codebattle.entity.Submission;
import com.codebattle.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    List<Submission> findByMatchAndUser(Match match, User user);

    List<Submission> findByMatch(Match match);
}
