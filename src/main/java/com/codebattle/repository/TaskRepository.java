package com.codebattle.repository;

import com.codebattle.entity.Task;
import com.codebattle.entity.enums.Difficulty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long>, TaskRepositoryCustom {

    List<Task> findByDifficulty(Difficulty difficulty);

    @Query("SELECT t FROM Task t WHERE SIZE(t.testCases) > 0 ORDER BY t.createdAt DESC")
    List<Task> findAllWithTests();
}
