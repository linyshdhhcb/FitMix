package com.fitmix.catalog.api;

import com.fitmix.catalog.domain.MaterialCatalogItem;
import com.fitmix.catalog.domain.MaterialSlot;

import java.util.List;

public record MaterialCatalogResponse(
        MaterialSlot slot,
        String sourceCode,
        String sourceUrl,
        List<String> groups,
        List<MaterialCatalogItem> items
) {
}
