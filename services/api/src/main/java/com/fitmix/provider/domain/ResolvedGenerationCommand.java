package com.fitmix.provider.domain;

public record ResolvedGenerationCommand(
        GenerationCommand command,
        String provider,
        String model
) {
}
