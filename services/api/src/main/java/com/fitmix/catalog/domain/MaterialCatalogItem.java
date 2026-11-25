package com.fitmix.catalog.domain;

public record MaterialCatalogItem(
        MaterialSlot slot,
        String id,
        String group,
        String title,
        String thumbnailUrl,
        String fullUrl,
        boolean adult,
        int people,
        String set
) {
}
