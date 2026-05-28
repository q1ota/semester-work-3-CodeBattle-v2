package com.codebattle.repository;

import com.codebattle.entity.Task;
import com.codebattle.entity.enums.Difficulty;

import java.util.List;

public interface TaskRepositoryCustom {
    List<Task> searchTasks(Difficulty difficulty, String title);
}
