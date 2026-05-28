package com.codebattle.controller;

import com.codebattle.service.SubmissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/submissions")
@RequiredArgsConstructor
@Tag(name = "Submissions", description = "Запуск и отправка решений задач")
public class SubmissionController {

    private final SubmissionService submissionService;

    record RunRequest(Long matchId, String code, String language) {}
    record SubmitRequest(Long matchId, String code, String language) {}

    @PostMapping("/run")
    @Operation(
        summary = "Запустить код",
        description = "Компилирует и запускает код в изолированном Docker-контейнере на примере теста. Результат не сохраняется.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Вывод программы (stdout/stderr)")
        }
    )
    public Map<String, Object> run(@RequestBody RunRequest req) {
        return submissionService.run(req.matchId(), req.code());
    }

    @PostMapping("/submit")
    @Operation(
        summary = "Отправить решение",
        description = "Прогоняет код по всем тест-кейсам задачи. При ACCEPTED фиксирует победителя матча.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Результат проверки: status, passedTests, totalTests")
        }
    )
    public Map<String, Object> submit(@RequestBody SubmitRequest req,
                                      @AuthenticationPrincipal UserDetails principal) {
        return submissionService.submit(req.matchId(), req.code(), req.language(), principal.getUsername());
    }
}
