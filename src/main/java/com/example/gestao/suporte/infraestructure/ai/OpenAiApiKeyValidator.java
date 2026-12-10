package com.example.gestao.suporte.infraestructure.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OpenAiApiKeyValidator {

    public OpenAiApiKeyValidator(@Value("${spring.ai.openai.api-key:}") String apiKey) {
        if (apiKey.isBlank() || apiKey.contains("${")) {
            throw new IllegalStateException(
                    "Invalid OpenAI API key configuration. Set OPENAI_API_KEY to a valid API key; "
                            + "do not use a literal placeholder such as ${OPENAI_API_KEY}."
            );
        }
    }
}
