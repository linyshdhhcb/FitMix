package com.fitmix.catalog.domain;

import java.util.List;

public record MaterialCatalog(
        MaterialSlot slot,
        String sourceCode,
        String sourceUrl,
        List<String> groups,
        List<MaterialCatalogItem> items
) {
    public MaterialCatalog {
        groups = List.copyOf(groups);
        items = List.copyOf(items);
    }
}
