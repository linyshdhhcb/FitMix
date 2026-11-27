package com.fitmix.generation.application;

import com.fitmix.generation.domain.OutfitWork;
import com.fitmix.generation.domain.OutfitGenerationRun;

import java.time.Instant;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutfitWorkStore {
    void startRun(UUID id, UUID userId, String prompt, Instant now);

    void failRun(UUID id, String errorCode, Instant now);

    List<OutfitGenerationRun> findRuns(UUID userId, int limit, long offset);

    void save(OutfitWork work);

    List<OutfitWork> findByUserId(UUID userId);

    Optional<OutfitWork> findByIdAndUserId(UUID id, UUID userId);
}
