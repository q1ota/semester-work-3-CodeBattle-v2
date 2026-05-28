package com.codebattle.converter;

import com.codebattle.entity.enums.Difficulty;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class StringToDifficultyConverter implements Converter<String, Difficulty> {

    @Override
    public Difficulty convert(String source) {
        if (source == null || source.isBlank()) return null;
        try {
            return Difficulty.valueOf(source.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Неверная сложность: \"" + source + "\". Допустимые значения: EASY, MEDIUM, HARD");
        }
    }
}
