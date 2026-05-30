package com.codebattle.controller;

import com.codebattle.entity.enums.Difficulty;
import com.codebattle.service.CodeforcesService;
import com.codebattle.service.TaskService;
import com.codebattle.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "CodeBattle API", description = "Публичный REST API: задачи, пользователи, интеграция с Codeforces")
public class ApiController {

    private final UserService userService;
    private final TaskService taskService;
    private final CodeforcesService codeforcesService;

    @GetMapping("/leaderboard")
    @Operation(
        summary = "Таблица лидеров",
        description = "Топ-10 пользователей по рейтингу",
        responses = @ApiResponse(responseCode = "200", description = "Список игроков")
    )
    public List<Map<String, Object>> leaderboard() {
        return userService.findAll().stream()
            .sorted((a, b) -> Integer.compare(b.getRating(), a.getRating()))
            .limit(10)
            .map(u -> Map.<String, Object>of(
                "username", u.getUsername(),
                "rating",   u.getRating(),
                "wins",     u.getWins()
            ))
            .collect(Collectors.toList());
    }

    @GetMapping("/tasks")
    @Operation(
        summary = "Список задач",
        description = "Все задачи с хотя бы одним тест-кейсом",
        responses = @ApiResponse(responseCode = "200", description = "Список задач")
    )
    public List<Map<String, Object>> tasks() {
        return taskService.findAllWithTests().stream()
            .map(t -> Map.<String, Object>of(
                "id",          t.getId(),
                "title",       t.getTitle(),
                "difficulty",  t.getDifficulty(),
                "timeLimit",   t.getTimeLimit(),
                "memoryLimit", t.getMemoryLimit(),
                "testCount",   t.getTestCases().size()
            ))
            .collect(Collectors.toList());
    }

    @GetMapping("/tasks/search")
    @Operation(
        summary = "Поиск задач",
        description = "Фильтрация задач по сложности и/или подстроке в названии - реализовано через JPA CriteriaBuilder",
        responses = @ApiResponse(responseCode = "200", description = "Отфильтрованные задачи")
    )
    public List<Map<String, Object>> searchTasks(
        @Parameter(description = "Сложность: EASY, MEDIUM, HARD")
        @RequestParam(required = false) String difficulty,
        @Parameter(description = "Подстрока в названии задачи")
        @RequestParam(required = false) String title
    ) {
        Difficulty diff = null;
        if (difficulty != null && !difficulty.isBlank()) {
            diff = Difficulty.valueOf(difficulty.trim().toUpperCase());
        }
        return taskService.searchTasks(diff, title).stream()
            .map(t -> Map.<String, Object>of(
                "id",         t.getId(),
                "title",      t.getTitle(),
                "difficulty", t.getDifficulty()
            ))
            .collect(Collectors.toList());
    }

    @GetMapping("/tasks/{id}")
    @Operation(
        summary = "Задача по ID",
        description = "Полные данные задачи с публичными тест-кейсами",
        responses = {
            @ApiResponse(responseCode = "200", description = "Задача найдена"),
            @ApiResponse(responseCode = "404", description = "Задача не найдена")
        }
    )
    public Map<String, Object> task(
        @Parameter(description = "ID задачи") @PathVariable Long id
    ) {
        var t = taskService.findById(id);
        var publicTests = t.getTestCases().stream()
            .filter(tc -> !tc.getHidden())
            .map(tc -> Map.of("input", tc.getInput(), "expectedOutput", tc.getExpectedOutput()))
            .collect(Collectors.toList());
        return Map.of(
            "id",          t.getId(),
            "title",       t.getTitle(),
            "description", t.getDescription(),
            "difficulty",  t.getDifficulty(),
            "timeLimit",   t.getTimeLimit(),
            "memoryLimit", t.getMemoryLimit(),
            "publicTests", publicTests
        );
    }

    // на будущее?
    @GetMapping("/codeforces/problems")
    @Operation(
        summary = "Задачи с Codeforces по сложности",
        description = "Получает 5 случайных задач с Codeforces (platform.codeforces.com) "
            + "для данного уровня сложности. Используется в admin-ке как подсказка при создании задачи. "
            + "EASY=800-1200, MEDIUM=1300-1800, HARD=1900+. Данные кешируются на 1 час.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Список задач с именем, рейтингом и ссылкой")
        }
    )
    public List<Map<String, Object>> cfProblems(
        @Parameter(description = "Уровень сложности: EASY, MEDIUM, HARD")
        @RequestParam(required = false, defaultValue = "EASY") String difficulty
    ) {
        return codeforcesService.getSuggestedProblems(difficulty, 5);
    }
}
