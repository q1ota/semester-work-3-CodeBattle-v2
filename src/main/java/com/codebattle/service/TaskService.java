package com.codebattle.service;

import com.codebattle.entity.Task;
import com.codebattle.entity.TestCase;
import com.codebattle.entity.User;
import com.codebattle.entity.enums.Difficulty;
import com.codebattle.exception.NotFoundException;
import com.codebattle.repository.TaskRepository;
import com.codebattle.repository.TestCaseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TaskService {

    private final TaskRepository taskRepo;
    private final TestCaseRepository testCaseRepo;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<Task> findAll() {
        return taskRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<Task> findAllWithTests() {
        return taskRepo.findAllWithTests();
    }

    @Transactional(readOnly = true)
    public Task findById(Long id) {
        return taskRepo.findById(id)
            .orElseThrow(() -> new NotFoundException("Задача не найдена"));
    }

    public Task create(String title, String description, String difficulty,
                       Integer timeLimit, Integer memoryLimit,
                       User author, MultipartFile testsFile) throws Exception {
        Task task = Task.builder()
            .title(title)
            .description(description)
            .difficulty(Difficulty.valueOf(difficulty))
            .timeLimit(timeLimit)
            .memoryLimit(memoryLimit)
            .createdBy(author)
            .build();
        task = taskRepo.save(task);

        if (testsFile != null && !testsFile.isEmpty()) {
            saveTestCases(task, testsFile);
        }
        return task;
    }

    public Task update(Long id, String title, String description, String difficulty,
                       Integer timeLimit, Integer memoryLimit, MultipartFile testsFile) throws Exception {
        Task task = findById(id);
        task.setTitle(title);
        task.setDescription(description);
        task.setDifficulty(Difficulty.valueOf(difficulty));
        task.setTimeLimit(timeLimit);
        task.setMemoryLimit(memoryLimit);

        if (testsFile != null && !testsFile.isEmpty()) {
            testCaseRepo.deleteByTask(task);
            task.getTestCases().clear();
            saveTestCases(task, testsFile);
        }
        return taskRepo.save(task);
    }

    public void delete(Long id) {
        taskRepo.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Task> searchTasks(Difficulty difficulty, String title) {
        return taskRepo.searchTasks(difficulty, title);
    }

    private void saveTestCases(Task task, MultipartFile file) throws Exception {
        var nodes = objectMapper.readTree(file.getInputStream());
        for (var node : nodes) {
            TestCase tc = TestCase.builder()
                .task(task)
                .input(node.get("input").asText())
                .expectedOutput(node.get("expectedOutput").asText())
                .hidden(node.has("hidden") && node.get("hidden").asBoolean())
                .build();
            testCaseRepo.save(tc);
            task.getTestCases().add(tc);
        }
    }
}
