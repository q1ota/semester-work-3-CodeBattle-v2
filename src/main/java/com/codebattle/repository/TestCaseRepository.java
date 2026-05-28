package com.codebattle.repository;

import com.codebattle.entity.Task;
import com.codebattle.entity.TestCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {
    List<TestCase> findByTask(Task task);
    void deleteByTask(Task task);
}
