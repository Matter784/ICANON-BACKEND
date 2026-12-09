package com.icanon.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI icanonOpenAPI() {
        return new OpenAPI()
                .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Authentication",
                                new SecurityScheme()
                                        .name("Authorization")
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        )
                        .addResponses("ErrorResponse",
                                new ApiResponse()
                                        .description("Error")
                                        .content(new Content().addMediaType(
                                                "application/json",
                                                new MediaType().schema(
                                                        new Schema<>().$ref("#/components/schemas/ErrorResponse")
                                                )
                                        )))
                )
                .info(new Info()
                        .title("Icanon API")
                        .version("1.0")
                        .description("Backend API for ICANON")
                );
    }

    @Bean
    public GroupedOpenApi authApi() {
        return GroupedOpenApi.builder()
                .group("auth")
                .pathsToMatch("/api/auth/**")
                .build();
    }

    @Bean
    public GroupedOpenApi customerApi() {
        return GroupedOpenApi.builder()
                .group("customer")
                .pathsToMatch("/api/customers/**")
                .build();
    }

    @Bean
    public GroupedOpenApi subscriptionApi() {
        return GroupedOpenApi.builder()
                .group("subscription")
                .pathsToMatch("/api/subscriptions/**")
                .build();
    }

    @Bean
    public GroupedOpenApi batchApi() {
        return GroupedOpenApi.builder()
                .group("batches")
                .pathsToMatch("/api/batches/**")
                .build();
    }

    @Bean
    public GroupedOpenApi billingApi() {
        return GroupedOpenApi.builder()
                .group("billing")
                .pathsToMatch("/api/billing/**")
                .build();
    }

    @Bean
    public GroupedOpenApi imageSearchApi() {
        return GroupedOpenApi.builder()
                .group("image-search")
                .pathsToMatch("/api/image-search/**")
                .build();
    }

    @Bean
    public GroupedOpenApi tokenApi() {
        return GroupedOpenApi.builder()
                .group("tokens")
                .pathsToMatch("/api/tokens/**")
                .build();
    }

}
