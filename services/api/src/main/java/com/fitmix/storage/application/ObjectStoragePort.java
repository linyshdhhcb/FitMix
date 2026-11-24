package com.fitmix.storage.application;

import java.io.InputStream;

public interface ObjectStoragePort {
    StoredObject put(String key, InputStream content, long contentLength, String mediaType);

    byte[] get(String key);

    void delete(String key);
}
