package com.founderlink.notification.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI startupServiceOpenAPI() {

        // 🔐 Define Security Scheme (JWT Bearer)
        SecurityScheme securityScheme = new SecurityScheme()
                .name("Authorization")
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT");

        SecurityRequirement securityRequirement = new SecurityRequirement()
                .addList("bearerAuth");

        return new OpenAPI()
                .info(new Info()
                        .title("Startup Service API")
                        .description("Startup idea management — FounderLink")
                        .version("1.0.0"))

                // Add security globally
                .addSecurityItem(securityRequirement)

                // Register security scheme
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", securityScheme));
    }
}