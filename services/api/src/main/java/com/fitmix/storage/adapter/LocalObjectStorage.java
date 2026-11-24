package com.fitmix.storage.adapter;

import com.fitmix.storage.application.ObjectStorageException;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.application.StoredObject;
import com.fitmix.storage.config.StorageProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Component
@ConditionalOnProperty(name = "fitmix.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalObjectStorage implements ObjectStoragePort {
    private final Path root;

    public LocalObjectStorage(StorageProperties properties) {
        this.root = properties.localRoot().toAbsolutePath().normalize();
    }

    @Override
    public StoredObject put(String key, InputStream content, long contentLength, String mediaType) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
            long storedSize = Files.size(target);
            if (storedSize != contentLength) {
                Files.deleteIfExists(target);
                throw new ObjectStorageException("Stored object size does not match declared size");
            }
            return new StoredObject(key, mediaType, storedSize);
        } catch (IOException exception) {
            throw new ObjectStorageException("Unable to store object", exception);
        }
    }

    @Override
    public byte[] get(String key) {
        try {
            return Files.readAllBytes(resolve(key));
        } catch (IOException exception) {
            throw new ObjectStorageException("Unable to read object", exception);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException exception) {
            throw new ObjectStorageException("Unable to delete object", exception);
        }
    }

    private Path resolve(String key) {
        if (key == null || key.isBlank() || key.startsWith("/") || key.contains("\\")) {
            throw new ObjectStorageException("Invalid object key");
        }
        Path resolved = root.resolve(key).normalize();
        if (!resolved.startsWith(root)) {
            throw new ObjectStorageException("Object key escapes storage root");
        }
        return resolved;
    }
}
