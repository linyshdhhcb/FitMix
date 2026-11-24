package com.fitmix.provider.application;

import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ResolvedGenerationCommand;

public interface ImageProviderAdapter {
    String providerId();

    boolean supports(ResolvedGenerationCommand command);

    GenerationResult generate(ResolvedGenerationCommand command);
}
