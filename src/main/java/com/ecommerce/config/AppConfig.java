package com.ecommerce.config;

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
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Configuration
public class AppConfig {

    @Value("${server.port:8080}")
    private String port;

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("DreamDev ECommerce API")
                        .description("DreamDev E-Commerce REST API — Moniepoint-quality fintech-inspired architecture.\n\n" +
                                "## Features\n" +
                                "- JWT Authentication with refresh tokens\n" +
                                "- Multi-vendor marketplace\n" +
                                "- Real-time order tracking\n" +
                                "- Paystack payment integration\n" +
                                "- **Free Spin Wheel** — daily prize engine\n" +
                                "- Email notifications for all events\n" +
                                "- Auto-cleanup of stale notifications (30 days)")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("ECommerce Platform")
                                .email("dev@ecommerce.com"))
                        .license(new License().name("MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:" + port).description("Local"),
                        new Server().url("https://api.ecommerce.com").description("Production")
                ))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Enter JWT token obtained from /api/v1/auth/login")));
    }
}
