package com.fitmix.storage.adapter;

import com.fitmix.storage.application.ObjectStorageException;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.application.StoredObject;
import com.fitmix.storage.config.StorageProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;

@Component
@ConditionalOnProperty(name = "fitmix.storage.type", havingValue = "s3")
public class S3ObjectStorage implements ObjectStoragePort {
    private final S3Client client;
    private final String bucket;

    public S3ObjectStorage(S3Client client, StorageProperties properties) {
        this.client = client;
        this.bucket = properties.bucket();
    }

    @Override
    public StoredObject put(String key, InputStream content, long contentLength, String mediaType) {
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(mediaType)
                    .contentLength(contentLength)
                    .build();
            client.putObject(request, RequestBody.fromInputStream(content, contentLength));
            return new StoredObject(key, mediaType, contentLength);
        } catch (S3Exception exception) {
            throw new ObjectStorageException("S3 putObject failed", exception);
        }
    }

    @Override
    public byte[] get(String key) {
        try (var response = client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build())) {
            return response.readAllBytes();
        } catch (S3Exception | IOException exception) {
            throw new ObjectStorageException("S3 getObject failed", exception);
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.deleteObject(request -> request.bucket(bucket).key(key));
        } catch (S3Exception exception) {
            throw new ObjectStorageException("S3 deleteObject failed", exception);
        }
    }
}
