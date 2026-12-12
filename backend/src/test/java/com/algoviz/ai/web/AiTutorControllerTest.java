package com.algoviz.ai.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.ai.api.AiModuleService;
import com.algoviz.ai.domain.AiProviderUsed;
import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AiTutorController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class AiTutorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiModuleService aiService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void askTutorRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/ai/tutor/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"HINT\",\"prompt\":\"Help me\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void askTutorValidatesPromptAndReturnsStructuredResponse() throws Exception {
        UUID userId = UUID.randomUUID();
        when(jwtService.parseAccessToken("jwt")).thenReturn(Optional.of(new AuthPrincipal(userId, "ada", "STUDENT")));
        when(aiService.askTutor(eq(userId), any()))
                .thenReturn(new AiModuleService.AiTutorResponse(
                        "Consider checking loop invariants.",
                        AiProviderUsed.FALLBACK,
                        true,
                        List.of("Bubble Sort Essentials"),
                        25));

        mockMvc.perform(post("/api/v1/ai/tutor/ask")
                        .header("Authorization", "Bearer jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"HINT\",\"prompt\":\"hi\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/ai/tutor/ask")
                        .header("Authorization", "Bearer jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"HINT\",\"prompt\":\"Why does my inner loop stop early?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providerUsed").value("FALLBACK"))
                .andExpect(jsonPath("$.fallbackUsed").value(true));
    }

    @Test
    void quotaStatusEndpointReturnsUserQuota() throws Exception {
        UUID userId = UUID.randomUUID();
        when(jwtService.parseAccessToken("jwt")).thenReturn(Optional.of(new AuthPrincipal(userId, "ada", "STUDENT")));
        when(aiService.getQuotaStatus(userId))
                .thenReturn(new AiModuleService.AiQuotaStatusResponse(
                        25, 3, 22, true, Instant.parse("2026-12-07T00:00:00Z")));

        mockMvc.perform(get("/api/v1/ai/tutor/quota").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingToday").value(22))
                .andExpect(jsonPath("$.aiEnabled").value(true));
    }
}
