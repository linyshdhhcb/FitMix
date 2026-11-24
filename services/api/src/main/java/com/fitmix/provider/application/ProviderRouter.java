package com.fitmix.provider.application;

import com.fitmix.provider.config.ProviderProperties;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ResolvedGenerationCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ProviderRouter implements ImageGenerationPort {
    private static final Logger log = LoggerFactory.getLogger(ProviderRouter.class);

    private final Map<String, ImageProviderAdapter> adapters;
    private final ProviderProperties properties;

    public ProviderRouter(List<ImageProviderAdapter> adapters, ProviderProperties properties) {
        this.adapters = indexAdapters(adapters);
        this.properties = properties;
    }

    @Override
    public GenerationResult generate(GenerationCommand command) {
        String providerId = normalizedOrDefault(command.provider(), properties.defaultProvider());
        String model = valueOrDefault(command.model(), properties.defaultModel());
        ImageProviderAdapter adapter = adapters.get(providerId);
        if (adapter == null) {
            log.error("No image provider adapter registered for '{}' (purpose {})", providerId, command.purpose());
            throw new ProviderNotAvailableException(providerId);
        }

        ResolvedGenerationCommand resolved = new ResolvedGenerationCommand(command, providerId, model);
        if (!adapter.supports(resolved)) {
            log.warn("Provider {} rejected model {} for purpose {}",
                    providerId, model, command.purpose());
            throw new UnsupportedGenerationException(providerId, model);
        }
        long startedAt = System.nanoTime();
        try {
            GenerationResult result = adapter.generate(resolved);
            log.info("Image generation {}/{} for {} returned {} image(s) in {} ms",
                    providerId, model, command.purpose(), result.images().size(), elapsedMillis(startedAt));
            return result;
        } catch (RuntimeException exception) {
            log.error("Image generation {}/{} for {} failed after {} ms",
                    providerId, model, command.purpose(), elapsedMillis(startedAt), exception);
            throw exception;
        }
    }

    private long elapsedMillis(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos).toMillis();
    }

    private Map<String, ImageProviderAdapter> indexAdapters(List<ImageProviderAdapter> candidates) {
        Map<String, ImageProviderAdapter> indexed = new HashMap<>();
        for (ImageProviderAdapter adapter : candidates) {
            String id = adapter.providerId().trim().toLowerCase(Locale.ROOT);
            if (id.isBlank() || indexed.putIfAbsent(id, adapter) != null) {
                throw new IllegalStateException("Image provider IDs must be non-empty and unique: " + id);
            }
        }
        return Map.copyOf(indexed);
    }

    private String normalizedOrDefault(String value, String defaultValue) {
        String selected = value == null || value.isBlank() ? defaultValue : value;
        if (selected == null || selected.isBlank()) {
            throw new ProviderNotAvailableException("<not configured>");
        }
        return selected.trim().toLowerCase(Locale.ROOT);
    }

    private String valueOrDefault(String value, String defaultValue) {
        String selected = value == null || value.isBlank() ? defaultValue : value;
        if (selected == null || selected.isBlank()) {
            throw new UnsupportedGenerationException("<not configured>", "<not configured>");
        }
        return selected.trim();
    }
}
