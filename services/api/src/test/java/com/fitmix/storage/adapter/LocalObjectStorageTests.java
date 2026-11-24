package com.fitmix.storage.adapter;

import com.fitmix.storage.application.ObjectStorageException;
import com.fitmix.storage.config.StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocalObjectStorageTests {
    @TempDir
    private Path root;

    @Test
    void storesReadsAndDeletesObject() {
        LocalObjectStorage storage = new LocalObjectStorage(properties());
        byte[] content = new byte[]{1, 2, 3, 4};

        storage.put("users/test/image.png", new ByteArrayInputStream(content), content.length, "image/png");

        assertArrayEquals(content, storage.get("users/test/image.png"));
        storage.delete("users/test/image.png");
        assertThrows(ObjectStorageException.class, () -> storage.get("users/test/image.png"));
    }

    @Test
    void rejectsPathTraversal() {
        LocalObjectStorage storage = new LocalObjectStorage(properties());

        assertThrows(ObjectStorageException.class, () -> storage.put(
                "../outside.png", new ByteArrayInputStream(new byte[]{1}), 1, "image/png"
        ));
    }

    private StorageProperties properties() {
        return new StorageProperties(
                "local", root, "fitmix", "us-east-1", "", "", "", true, 10_485_760
        );
    }
}
