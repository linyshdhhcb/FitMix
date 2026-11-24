package com.fitmix.provider.application;

import com.fitmix.provider.config.ProviderProperties;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ResolvedGenerationCommand;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ProviderRouter implements ImageGenerationPort {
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
            throw new ProviderNotAvailableException(providerId);
        }

        ResolvedGenerationCommand resolved = new ResolvedGenerationCommand(command, providerId, model);
        if (!adapter.supports(resolved)) {
            throw new UnsupportedGenerationException(providerId, model);
        }
        return adapter.generate(resolved);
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
