package com.codebattle.config;

import com.codebattle.converter.StringToDifficultyConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final StringToDifficultyConverter difficultyConverter;

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(difficultyConverter);
    }
}
