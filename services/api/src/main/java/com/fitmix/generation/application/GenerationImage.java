package com.fitmix.generation.application;

import com.fitmix.provider.domain.ReferenceImageRole;

import java.io.InputStream;

public record GenerationImage(
        ReferenceImageRole role,
        String filename,
        String mediaType,
        long size,
        InputStream content
) {
}
