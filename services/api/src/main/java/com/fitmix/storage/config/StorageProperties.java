package com.fitmix.storage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties("fitmix.storage")
public record StorageProperties(
        String type,
        Path localRoot,
        String bucket,
        String region,
        String endpoint,
        String accessKey,
        String secretKey,
        boolean pathStyleAccess,
        long maxUploadBytes
) {
}
