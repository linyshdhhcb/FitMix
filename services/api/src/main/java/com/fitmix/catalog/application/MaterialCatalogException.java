package com.fitmix.catalog.application;

public class MaterialCatalogException extends RuntimeException {
    public MaterialCatalogException(String message, Throwable cause) {
        super(message, cause);
    }

    public MaterialCatalogException(String message) {
        super(message);
    }
}
