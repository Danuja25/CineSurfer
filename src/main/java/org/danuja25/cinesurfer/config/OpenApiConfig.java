package org.danuja25.cinesurfer.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Global OpenAPI / Swagger UI configuration for CineSurfer.
 * <p>
 * Accessible at {@code /swagger-ui.html} (or {@code /swagger-ui/index.html}).
 * The raw spec is served at {@code /v3/api-docs}.
 */
@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private int serverPort;

    @Bean
    public OpenAPI cineSurferOpenApi() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("CineSurfer API")
                        .description("""
                                CineSurfer – A movie and TV show suggestion, tracking, and management application.

                                ## Authentication
                                Most endpoints require a **Bearer JWT** token obtained from Keycloak or the `/api/auth/login` endpoint.
                                Public endpoints (e.g. WebAuthn authenticate) do not require a token.

                                ## Rate Limiting
                                The LLM Chat endpoint (`/api/chat`) enforces per-user rate limiting.
                                Check the `X-RateLimit-Remaining` response header.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Danuja25")
                                .url("https://github.com/Danuja25"))
                        .license(new License()
                                .name("Private")
                                .url("https://github.com/Danuja25/CineSurfer")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Local development")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Keycloak or WebAuthn JWT token")));
    }
}
