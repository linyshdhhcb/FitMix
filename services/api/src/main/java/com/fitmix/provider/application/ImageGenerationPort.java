package com.fitmix.provider.application;

import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationResult;

public interface ImageGenerationPort {
    GenerationResult generate(GenerationCommand command);
}
