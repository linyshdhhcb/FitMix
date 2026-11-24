package com.fitmix.provider.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("fitmix.provider")
public record ProviderProperties(String defaultProvider, String defaultModel) {
}
