package com.fitmix.generation.application;

import com.fitmix.generation.domain.OutfitWork;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutfitWorkStore {
    void save(OutfitWork work);

    List<OutfitWork> findByUserId(UUID userId);

    Optional<OutfitWork> findByIdAndUserId(UUID id, UUID userId);
}
