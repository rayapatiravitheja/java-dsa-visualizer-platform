package com.algoviz.ai.service;

import com.algoviz.ai.domain.AiTutorMode;
import java.util.List;

public interface AiTutorProvider {

    record PromptContext(
            AiTutorMode mode,
            String sanitizedPrompt,
            String lessonContext,
            String challengeContext,
            String codeSnippet,
            String errorMessage,
            List<String> ragExcerpts,
            List<String> sourceTitles) {}

    record ProviderResult(String answerMarkdown, int estimatedTokens) {}

    class ProviderUnavailableException extends RuntimeException {
        public ProviderUnavailableException(String message) {
            super(message);
        }

        public ProviderUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    ProviderResult generate(PromptContext context);
}
