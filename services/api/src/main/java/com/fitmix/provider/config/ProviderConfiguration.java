package com.fitmix.provider.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({ProviderProperties.class, OpenAiProviderProperties.class})
public class ProviderConfiguration {
}
