package com.example.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {
    @Bean
    WebClient accountWebClient(@Value("${account-service.base-url}") String base) {
        return WebClient.builder().baseUrl(base).build();
    }
}
