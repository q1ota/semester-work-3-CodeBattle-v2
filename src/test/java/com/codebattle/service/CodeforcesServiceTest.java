package com.codebattle.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CodeforcesServiceTest {

    @Mock RestTemplate restTemplate;
    @InjectMocks CodeforcesService codeforcesService;

    private Map<String, Object> problem(String name, int rating) {
        return Map.of("contestId", 1, "index", "A", "name", name, "rating", rating);
    }

    @SuppressWarnings("unchecked")
    private void mockCfApi(List<Map<String, Object>> problems) {
        Map<String, Object> result = Map.of("problems", problems);
        Map<String, Object> response = Map.of("status", "OK", "result", result);
        when(restTemplate.getForObject(anyString(), eq(Map.class))).thenReturn(response);
    }

    @Test
    void getSuggestedProblems_easy_filtersCorrectly() {
        mockCfApi(List.of(
            problem("Easy Task",   900),
            problem("Medium Task", 1500),
            problem("Hard Task",   2000)
        ));

        var result = codeforcesService.getSuggestedProblems("EASY", 5);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).get("name")).isEqualTo("Easy Task");
    }

    @Test
    void getSuggestedProblems_medium_filtersCorrectly() {
        mockCfApi(List.of(
            problem("Easy Task",   900),
            problem("Medium Task", 1500),
            problem("Hard Task",   2000)
        ));

        var result = codeforcesService.getSuggestedProblems("MEDIUM", 5);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).get("name")).isEqualTo("Medium Task");
    }

    @Test
    void getSuggestedProblems_limitApplied() {
        List<Map<String, Object>> problems = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            problems.add(problem("Task " + i, 900));
        }
        mockCfApi(problems);

        var result = codeforcesService.getSuggestedProblems("EASY", 3);

        assertThat(result).hasSize(3);
    }

    @Test
    void getSuggestedProblems_apiUnavailable_returnsEmpty() {
        when(restTemplate.getForObject(anyString(), eq(Map.class)))
            .thenThrow(new RuntimeException("Connection refused"));

        var result = codeforcesService.getSuggestedProblems("EASY", 5);

        assertThat(result).isEmpty();
    }

    @Test
    void getSuggestedProblems_nullDifficulty_returnsAnyRating() {
        mockCfApi(List.of(
            problem("Easy Task",   900),
            problem("Hard Task",   2500)
        ));

        var result = codeforcesService.getSuggestedProblems(null, 5);

        assertThat(result).hasSize(2);
    }

    @Test
    void getSuggestedProblems_resultContainsUrl() {
        mockCfApi(List.of(problem("Sum", 800)));

        var result = codeforcesService.getSuggestedProblems("EASY", 1);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).get("url").toString()).contains("codeforces.com");
        assertThat(result.get(0)).containsKeys("name", "rating", "contestId", "index", "url");
    }
}
