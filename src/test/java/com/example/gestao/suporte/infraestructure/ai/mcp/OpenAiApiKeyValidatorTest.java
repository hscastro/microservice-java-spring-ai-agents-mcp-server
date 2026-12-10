package com.example.gestao.suporte.infraestructure.ai.mcp;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.gestao.suporte.infraestructure.ai.OpenAiApiKeyValidator;
import org.junit.jupiter.api.Test;

class OpenAiApiKeyValidatorTest {

    @Test
    void acceptsConfiguredApiKey() {
        assertDoesNotThrow(() -> new OpenAiApiKeyValidator("configured-api-key"));
    }

    @Test
    void rejectsMissingApiKey() {
        assertThrows(IllegalStateException.class, () -> new OpenAiApiKeyValidator(""));
    }

    @Test
    void rejectsLiteralEnvironmentPlaceholder() {
        assertThrows(
                IllegalStateException.class,
                () -> new OpenAiApiKeyValidator("${OPENAI_API_KEY}")
        );
    }
}
