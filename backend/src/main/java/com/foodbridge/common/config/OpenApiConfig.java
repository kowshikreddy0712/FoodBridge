package com.foodbridge.common.config;

import java.util.List;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI foodBridgeOpenApi() {
        String schemeName = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("FoodBridge API")
                .version("1.0.0")
                .description("Surplus food marketplace, logistics workflow, and verified handover API"))
            .addSecurityItem(new SecurityRequirement().addList(schemeName))
            .components(new Components().addSecuritySchemes(schemeName,
                new SecurityScheme()
                    .name(schemeName)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
            ));
    }

    @Bean
    public OpenApiCustomizer publicAuthenticationEndpoints() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }
            for (String path : List.of("/api/auth/register", "/api/auth/login")) {
                PathItem pathItem = openApi.getPaths().get(path);
                if (pathItem != null && pathItem.getPost() != null) {
                    pathItem.getPost().setSecurity(List.of());
                }
            }
        };
    }
}
