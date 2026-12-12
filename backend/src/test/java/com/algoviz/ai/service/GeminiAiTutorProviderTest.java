package com.algoviz.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.algoviz.ai.config.AiHttpConfig;
import com.algoviz.ai.domain.AiTutorMode;
import com.algoviz.core.config.AppProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiAiTutorProviderTest {

    private MockRestServiceServer server;
    private GeminiAiTutorProvider provider;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        AppProperties props = new AppProperties(
                null,
                null,
                new AppProperties.Ai(true, "secret-gemini-key", 25, 500, "gemini-2.5-flash", "https://gemini.test"),
                null);
        provider = new GeminiAiTutorProvider(props, builder);
    }

    @Test
    void generateExtractsMarkdownAndIsolatesUntrustedStudentInput() {
        server.expect(requestTo("https://gemini.test/v1beta/models/gemini-2.5-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "secret-gemini-key"))
                .andExpect(jsonPath("$.system_instruction.parts[0].text").isNotEmpty())
                .andExpect(jsonPath("$.contents[0].parts[0].text")
                        .value(org.hamcrest.Matchers.containsString("<untrusted_student_input>")))
                .andRespond(withSuccess(
                        """
                        {
                          "candidates": [
                            {
                              "finishReason": "STOP",
                              "content": {
                                "parts": [
                                  { "text": "Bubble Sort takes O(n^2) worst-case time." }
                                ]
                              }
                            }
                          ]
                        }
                        """,
                        MediaType.APPLICATION_JSON));

        AiTutorProvider.ProviderResult result = provider.generate(new AiTutorProvider.PromptContext(
                AiTutorMode.EXPLAIN_ALGORITHM,
                "Why is Bubble Sort quadratic?",
                "Bubble Sort Essentials (O(n^2))",
                "",
                "for (int i = 0; i < n; i++) {}",
                "",
                List.of("Bubble Sort compares adjacent elements."),
                List.of("Bubble Sort Essentials")));

        assertThat(result.answerMarkdown()).isEqualTo("Bubble Sort takes O(n^2) worst-case time.");
        assertThat(result.estimatedTokens()).isPositive();
        server.verify();
    }

    @Test
    void generateThrowsProviderUnavailableOn429AndOpensCooldownCircuitBreaker() {
        server.expect(requestTo("https://gemini.test/v1beta/models/gemini-2.5-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        AiTutorProvider.PromptContext context = new AiTutorProvider.PromptContext(
                AiTutorMode.HINT, "Give me a hint", "", "", "", "", List.of(), List.of());

        assertThatThrownBy(() -> provider.generate(context))
                .isInstanceOf(AiTutorProvider.ProviderUnavailableException.class);

        // Circuit breaker cooldown must fail fast without firing another HTTP request
        assertThatThrownBy(() -> provider.generate(context))
                .isInstanceOf(AiTutorProvider.ProviderUnavailableException.class)
                .hasMessageContaining("cooldown");
        server.verify();
    }

    @Test
    void generateThrowsProviderUnavailableWhenApiKeyMissingOrSafetyBlocked() {
        AppProperties noKeyProps = new AppProperties(
                null,
                null,
                new AppProperties.Ai(true, "  ", 25, 500, "gemini-2.5-flash", "https://gemini.test"),
                null);
        GeminiAiTutorProvider noKeyProvider = new GeminiAiTutorProvider(noKeyProps, RestClient.builder());
        AiTutorProvider.PromptContext context = new AiTutorProvider.PromptContext(
                AiTutorMode.EXPLAIN_CODE, "Explain this loop", "", "", "while(true){}", "", List.of(), List.of());

        assertThatThrownBy(() -> noKeyProvider.generate(context))
                .isInstanceOf(AiTutorProvider.ProviderUnavailableException.class);

        server.expect(requestTo("https://gemini.test/v1beta/models/gemini-2.5-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        """
                        {
                          "promptFeedback": { "blockReason": "SAFETY" },
                          "candidates": []
                        }
                        """,
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> provider.generate(context))
                .isInstanceOf(AiTutorProvider.ProviderUnavailableException.class);
        server.verify();
    }

    @Test
    void buildSystemInstructionSpecializesAllFiveModes() {
        String hint = GeminiAiTutorProvider.buildSystemInstruction(AiTutorMode.HINT);
        String debug = GeminiAiTutorProvider.buildSystemInstruction(AiTutorMode.DEBUG_ERROR);
        String explainCode = GeminiAiTutorProvider.buildSystemInstruction(AiTutorMode.EXPLAIN_CODE);
        String explainAlgo = GeminiAiTutorProvider.buildSystemInstruction(AiTutorMode.EXPLAIN_ALGORITHM);
        String practiceQ = GeminiAiTutorProvider.buildSystemInstruction(AiTutorMode.GENERATE_PRACTICE_QUESTION);

        assertThat(hint).contains("NEVER output a complete working solution");
        assertThat(debug).contains("compiler or runtime error");
        assertThat(explainCode).contains("control flow");
        assertThat(explainAlgo).contains("complexity");
        assertThat(practiceQ).contains("practice question");
    }

    @Test
    void circuitBreakerRecoversAfterCooldownExpiresAndAiHttpConfigSetsTimeouts() {
        AtomicReference<Instant> current = new AtomicReference<>(Instant.parse("2026-12-09T10:00:00Z"));
        Clock mutableClock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return current.get();
            }
        };

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer timedServer = MockRestServiceServer.bindTo(builder).build();
        AppProperties props = new AppProperties(
                null,
                null,
                new AppProperties.Ai(true, "secret-gemini-key", 25, 500, "gemini-2.5-flash", "https://gemini.test"),
                null);
        GeminiAiTutorProvider timedProvider = new GeminiAiTutorProvider(props, builder, mutableClock);

        timedServer
                .expect(requestTo("https://gemini.test/v1beta/models/gemini-2.5-flash:generateContent"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        timedServer
                .expect(requestTo("https://gemini.test/v1beta/models/gemini-2.5-flash:generateContent"))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Recovered OK\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        AiTutorProvider.PromptContext context = new AiTutorProvider.PromptContext(
                AiTutorMode.EXPLAIN_ALGORITHM, "Explain BFS", "", "", "", "", List.of(), List.of());

        assertThatThrownBy(() -> timedProvider.generate(context))
                .isInstanceOf(AiTutorProvider.ProviderUnavailableException.class);

        current.set(current.get().plusSeconds(61));
        AiTutorProvider.ProviderResult recovered = timedProvider.generate(context);
        assertThat(recovered.answerMarkdown()).isEqualTo("Recovered OK");
        timedServer.verify();

        RestClient.Builder timeoutBuilder = RestClient.builder();
        new AiHttpConfig().aiRestClientCustomizer().customize(timeoutBuilder);
        assertThat(timeoutBuilder.build()).isNotNull();
        assertThat(AiHttpConfig.CONNECT_TIMEOUT).isEqualByComparingTo(java.time.Duration.ofSeconds(4));
        assertThat(AiHttpConfig.READ_TIMEOUT).isEqualByComparingTo(java.time.Duration.ofSeconds(12));
        assertThat(JdkClientHttpRequestFactory.class).isNotNull();
    }
}
