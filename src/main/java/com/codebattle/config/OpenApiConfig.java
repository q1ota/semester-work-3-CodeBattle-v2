package com.codebattle.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI codeBattleOpenApi() {
        SecurityScheme cookieAuth = new SecurityScheme()
            .type(SecurityScheme.Type.APIKEY)
            .in(SecurityScheme.In.COOKIE)
            .name("JSESSIONID");

        return new OpenAPI()
            .info(new Info()
                .title("CodeBattle API")
                .version("1.0")
                .description("REST API для платформы соревновательного программирования CodeBattle")
                .contact(new Contact().name("CodeBattle").email("codebattle@example.com")))
            .components(new Components().addSecuritySchemes("cookieAuth", cookieAuth))
            .addSecurityItem(new SecurityRequirement().addList("cookieAuth"));
    }
}
