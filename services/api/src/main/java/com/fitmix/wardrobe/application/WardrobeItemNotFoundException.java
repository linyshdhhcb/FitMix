package com.fitmix.wardrobe.application;

public class WardrobeItemNotFoundException extends RuntimeException {
    public WardrobeItemNotFoundException() {
        super("Wardrobe item was not found");
    }
}
