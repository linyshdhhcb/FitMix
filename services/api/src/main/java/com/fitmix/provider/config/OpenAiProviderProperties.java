package com.fitmix.provider.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("fitmix.provider.openai")
public record OpenAiProviderProperties(
        boolean enabled,
        String baseUrl,
        String apiKey,
        String organization,
        String project,
        Duration connectTimeout,
        Duration readTimeout
) {
}
