package com.algoviz.gamification.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.gamification.service.GamificationServiceImpl;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GamificationController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class GamificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GamificationServiceImpl gamificationService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void gamificationEndpointsRequireAuthAndReturnProfileAndLeaderboard() throws Exception {
        UUID userId = UUID.randomUUID();
        when(jwtService.parseAccessToken("jwt")).thenReturn(Optional.of(new AuthPrincipal(userId, "ada", "STUDENT")));
        when(gamificationService.getProfile(userId))
                .thenReturn(new GamificationServiceImpl.GamificationProfileResponse(250, 4, 7, List.of()));
        when(gamificationService.getLeaderboard(PageRequest.of(0, 20)))
                .thenReturn(new PagedResponse<>(
                        0,
                        20,
                        1,
                        1,
                        false,
                        List.of(new GamificationServiceImpl.LeaderboardEntry(1, "Ada", 250, 4))));

        mockMvc.perform(get("/api/v1/gamification/me").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalXp").value(250));

        mockMvc.perform(get("/api/v1/gamification/leaderboard").header("Authorization", "Bearer jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].displayName").value("Ada"));
    }
}
