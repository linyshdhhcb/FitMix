package com.fitmix.wardrobe.application;

import com.fitmix.wardrobe.domain.WardrobeItem;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WardrobeItemStore {
    void save(WardrobeItem item);

    List<WardrobeItem> findByUserId(UUID userId);

    Optional<WardrobeItem> findByIdAndUserId(UUID id, UUID userId);
}
