package com.fitmix.generation.domain;

import java.time.Instant;
import java.util.UUID;

public record OutfitGenerationRun(UUID id, String prompt, Status status, String errorCode,
                                  Instant createdAt, Instant finishedAt) {
    public enum Status { PROCESSING, COMPLETED, FAILED, UNCONFIRMED }

    public OutfitGenerationRun withoutConfirmedOutcome() {
        return new OutfitGenerationRun(id, prompt, Status.UNCONFIRMED, errorCode, createdAt, finishedAt);
    }
}
