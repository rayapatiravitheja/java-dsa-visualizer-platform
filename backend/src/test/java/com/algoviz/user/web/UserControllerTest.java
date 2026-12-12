package com.algoviz.user.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import com.algoviz.user.api.UserModuleService;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.ThemePreference;
import com.algoviz.user.domain.UserRole;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserModuleService userService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void authenticatedStudentCanFetchAndUpdateOwnProfile() throws Exception {
        UUID userId = UUID.randomUUID();
        when(jwtService.parseAccessToken("valid-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(userId, "ada", "STUDENT")));
        UserProfileDto profile = new UserProfileDto(
                userId,
                "ada@example.com",
                "ada",
                "Ada",
                "Java learner",
                UserRole.STUDENT,
                true,
                ThemePreference.DARK,
                45,
                false,
                Instant.now());
        when(userService.getProfile(userId)).thenReturn(profile);
        when(userService.updateProfile(eq(userId), any())).thenReturn(profile);

        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer valid-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ada"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer valid-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Ada",
                                  "themePreference": "DARK",
                                  "dailyGoalMinutes": 45
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyGoalMinutes").value(45));
    }
}
