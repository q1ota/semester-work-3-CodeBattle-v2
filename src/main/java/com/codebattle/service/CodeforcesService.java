package com.codebattle.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CodeforcesService {

    private static final String CF_PROBLEMS_API =
        "https://codeforces.com/api/problemset.problems?tags=implementation";

    private final RestTemplate restTemplate;

    private volatile List<Map<String, Object>> cachedProblems;
    private volatile long cacheTimestamp = 0;
    private static final long CACHE_TTL_MS = 3_600_000L;

    public List<Map<String, Object>> getSuggestedProblems(String difficulty, int limit) {
        try {
            List<Map<String, Object>> all = loadProblems();
            int[] range = ratingRange(difficulty);

            List<Map<String, Object>> filtered = new ArrayList<>();
            for (var p : all) {
                Object rating = p.get("rating");
                if (rating instanceof Number n && n.intValue() >= range[0] && n.intValue() <= range[1]) {
                    filtered.add(p);
                }
            }

            Collections.shuffle(filtered);
            return filtered.stream()
                .limit(limit)
                .map(p -> {
                    String contestId = String.valueOf(p.getOrDefault("contestId", ""));
                    String index    = String.valueOf(p.getOrDefault("index", ""));
                    return Map.<String, Object>of(
                        "name",      p.getOrDefault("name", ""),
                        "rating",    p.getOrDefault("rating", 0),
                        "contestId", contestId,
                        "index",     index,
                        "url", "https://codeforces.com/problemset/problem/" + contestId + "/" + index
                    );
                })
                .toList();

        } catch (Exception e) {
            log.warn("Codeforces API недоступен: {}", e.getMessage());
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> loadProblems() {
        long now = System.currentTimeMillis();
        if (cachedProblems == null || now - cacheTimestamp > CACHE_TTL_MS) {
            log.info("Обновление кэша задач Codeforces...");
            var raw = restTemplate.getForObject(CF_PROBLEMS_API, Map.class);
            if (raw != null && "OK".equals(raw.get("status"))) {
                var result = (Map<String, Object>) raw.get("result");
                cachedProblems = (List<Map<String, Object>>) result.get("problems");
                cacheTimestamp = now;
                log.info("Загружено {} задач с Codeforces", cachedProblems.size());
            }
        }
        return cachedProblems != null ? cachedProblems : List.of();
    }

    private int[] ratingRange(String difficulty) {
        if (difficulty == null) return new int[]{800, 3500};
        return switch (difficulty.toUpperCase()) {
            case "EASY"   -> new int[]{800, 1200};
            case "MEDIUM" -> new int[]{1300, 1800};
            case "HARD"   -> new int[]{1900, 3500};
            default       -> new int[]{800, 3500};
        };
    }
}
