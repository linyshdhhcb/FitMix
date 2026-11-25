package com.fitmix.catalog.api;

import com.fitmix.catalog.application.MaterialCatalogService;
import com.fitmix.catalog.domain.MaterialCatalog;
import com.fitmix.catalog.domain.MaterialSlot;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/material-catalogs")
public class MaterialCatalogController {
    private final MaterialCatalogService service;

    public MaterialCatalogController(MaterialCatalogService service) { this.service = service; }

    @GetMapping("/{slot}")
    public MaterialCatalogResponse get(@PathVariable MaterialSlot slot, @RequestParam(defaultValue = "false") boolean adult) {
        MaterialCatalog catalog = service.catalog(slot, adult);
        return new MaterialCatalogResponse(catalog.slot(), catalog.sourceCode(), catalog.sourceUrl(), catalog.groups(), catalog.items());
    }
}
