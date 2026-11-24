package com.fitmix.provider.application;

import com.fitmix.provider.config.ProviderProperties;
import com.fitmix.provider.domain.GeneratedImage;
import com.fitmix.provider.domain.GenerationBackground;
import com.fitmix.provider.domain.GenerationCommand;
import com.fitmix.provider.domain.GenerationOperation;
import com.fitmix.provider.domain.GenerationPurpose;
import com.fitmix.provider.domain.GenerationResult;
import com.fitmix.provider.domain.ResolvedGenerationCommand;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProviderRouterTests {

    @Test
    void routesToConfiguredDefaultProviderAndModel() {
        RecordingAdapter openAi = new RecordingAdapter("openai", true);
        ProviderRouter router = new ProviderRouter(
                List.of(openAi),
                new ProviderProperties("openai", "gpt-image-2")
        );

        GenerationResult result = router.generate(command(null, null));

        assertEquals("openai", result.provider());
        assertEquals("gpt-image-2", result.model());
        assertEquals("openai", openAi.received.provider());
        assertEquals("gpt-image-2", openAi.received.model());
    }

    @Test
    void explicitProviderOverridesDefaultWithoutBusinessConditionals() {
        RecordingAdapter openAi = new RecordingAdapter("openai", true);
        RecordingAdapter gemini = new RecordingAdapter("gemini", true);
        ProviderRouter router = new ProviderRouter(
                List.of(openAi, gemini),
                new ProviderProperties("openai", "gpt-image-2")
        );

        GenerationResult result = router.generate(command("gemini", "gemini-image-model"));

        assertEquals("gemini", result.provider());
        assertEquals("gemini-image-model", result.model());
    }

    @Test
    void rejectsUnsupportedCapabilityBeforeBillableCall() {
        RecordingAdapter adapter = new RecordingAdapter("openai", false);
        ProviderRouter router = new ProviderRouter(
                List.of(adapter),
                new ProviderProperties("openai", "gpt-image-2")
        );

        assertThrows(UnsupportedGenerationException.class, () -> router.generate(command(null, null)));
        assertEquals(0, adapter.calls);
    }

    @Test
    void rejectsDuplicateProviderIdsAtStartup() {
        assertThrows(IllegalStateException.class, () -> new ProviderRouter(
                List.of(new RecordingAdapter("openai", true), new RecordingAdapter("OPENAI", true)),
                new ProviderProperties("openai", "gpt-image-2")
        ));
    }

    private GenerationCommand command(String provider, String model) {
        return new GenerationCommand(
                GenerationPurpose.ANALYSIS_GARMENT,
                GenerationOperation.EDIT,
                "Create a clean garment asset",
                List.of(),
                1,
                "1024x1024",
                "high",
                GenerationBackground.TRANSPARENT,
                provider,
                model,
                "test-idempotency-key"
        );
    }

    private static final class RecordingAdapter implements ImageProviderAdapter {
        private final String id;
        private final boolean supported;
        private ResolvedGenerationCommand received;
        private int calls;

        private RecordingAdapter(String id, boolean supported) {
            this.id = id;
            this.supported = supported;
        }

        @Override
        public String providerId() {
            return id;
        }

        @Override
        public boolean supports(ResolvedGenerationCommand command) {
            received = command;
            return supported;
        }

        @Override
        public GenerationResult generate(ResolvedGenerationCommand command) {
            calls++;
            return new GenerationResult(
                    command.provider(),
                    command.model(),
                    List.of(new GeneratedImage(new byte[]{1, 2, 3}, "image/png")),
                    "provider-request-id"
            );
        }
    }
}
