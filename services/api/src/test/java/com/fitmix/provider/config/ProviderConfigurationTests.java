package com.fitmix.provider.config;

import com.fitmix.provider.adapter.openai.OpenAiImageProviderAdapter;
import com.fitmix.storage.application.ObjectStoragePort;
import com.fitmix.storage.application.StoredObject;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ProviderConfigurationTests {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(ProviderConfiguration.class, OpenAiImageProviderAdapter.class)
            .withBean(ObjectStoragePort.class, NoopObjectStorage::new);

    @Test
    void registersOpenAiAdapterWhenProviderEnabled() {
        runner.withPropertyValues(
                        "fitmix.provider.openai.enabled=true",
                        "fitmix.provider.openai.api-key=test-key",
                        "fitmix.provider.openai.base-url=http://127.0.0.1:1",
                        "fitmix.provider.openai.connect-timeout=1s",
                        "fitmix.provider.openai.read-timeout=1s")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(OpenAiImageProviderAdapter.class);
                    assertThat(context.getBean(OpenAiImageProviderAdapter.class).providerId()).isEqualTo("openai");
                });
    }

    @Test
    void skipsOpenAiAdapterWhenProviderDisabled() {
        runner.withPropertyValues("fitmix.provider.openai.enabled=false")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(OpenAiImageProviderAdapter.class);
                });
    }

    private static final class NoopObjectStorage implements ObjectStoragePort {
        @Override
        public StoredObject put(String key, InputStream content, long contentLength, String mediaType) {
            throw new UnsupportedOperationException();
        }

        @Override
        public byte[] get(String key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void delete(String key) {
            throw new UnsupportedOperationException();
        }
    }
}
