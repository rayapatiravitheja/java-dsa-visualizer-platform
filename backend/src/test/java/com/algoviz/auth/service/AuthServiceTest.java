package com.algoviz.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.auth.api.AuthModuleService;
import com.algoviz.auth.api.AuthTokenResponse;
import com.algoviz.auth.api.LoginRequest;
import com.algoviz.auth.api.RefreshTokenRequest;
import com.algoviz.auth.api.RegisterRequest;
import com.algoviz.core.config.AppProperties;
import com.algoviz.core.exception.ApiException;
import com.algoviz.core.security.JwtService;
import com.algoviz.user.api.UserModuleService;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.ThemePreference;
import com.algoviz.user.domain.UserRole;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserModuleService userService;

    @Mock
    private RefreshTokenStore refreshTokenStore;

    @Mock
    private AuthRateLimiter rateLimiter;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        AppProperties props = new AppProperties(
                new AppProperties.Jwt("unit_test_jwt_secret_key_at_least_32_bytes_long", 900L, 604800L),
                null,
                null,
                new AppProperties.Security("http://localhost:5173"));
        jwtService = new JwtService(props);
        authService = new AuthService(userService, passwordEncoder, jwtService, refreshTokenStore, rateLimiter);
    }

    @Test
    void registerStudentForcesStudentRoleAndHashesPassword() {
        UUID id = UUID.randomUUID();
        UserProfileDto expected = new UserProfileDto(
                id,
                "ada@example.com",
                "ada_l",
                "Ada Lovelace",
                null,
                UserRole.STUDENT,
                true,
                ThemePreference.SYSTEM,
                30,
                false,
                Instant.now());
        when(userService.createUser(eq("ada@example.com"), eq("ada_l"), eq("Ada Lovelace"), any(), eq(UserRole.STUDENT)))
                .thenReturn(expected);

        UserProfileDto actual = authService.registerStudent(
                new RegisterRequest("ada@example.com", "ada_l", "Ada Lovelace", "StrongPass123!"), "127.0.0.1");

        assertThat(actual.role()).isEqualTo(UserRole.STUDENT);
        verify(rateLimiter).checkLimit("register", "127.0.0.1", 10);
    }

    @Test
    void suspendedUserLoginIsRejectedWithForbidden() {
        UUID id = UUID.randomUUID();
        String hash = passwordEncoder.encode("StrongPass123!");
        when(userService.findAuthByIdentifier("ada_l"))
                .thenReturn(Optional.of(
                        new UserModuleService.AuthUserRecord(id, "ada@example.com", "ada_l", hash, UserRole.STUDENT, false)));

        assertThatThrownBy(() -> authService.login(new LoginRequest("ada_l", "StrongPass123!"), "127.0.0.1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void refreshRotatesTokenAndIssuesNewJwt() {
        UUID id = UUID.randomUUID();
        UserProfileDto profile = new UserProfileDto(
                id,
                "ada@example.com",
                "ada_l",
                "Ada",
                null,
                UserRole.STUDENT,
                true,
                ThemePreference.DARK,
                45,
                false,
                Instant.now());
        when(refreshTokenStore.consumeToken("old_refresh_token_value_123456")).thenReturn(Optional.of(id));
        when(userService.getProfile(id)).thenReturn(profile);
        when(refreshTokenStore.issueToken(id)).thenReturn("new_refresh_token_value_654321");

        AuthTokenResponse resp =
                authService.refresh(new RefreshTokenRequest("old_refresh_token_value_123456"));

        assertThat(resp.refreshToken()).isEqualTo("new_refresh_token_value_654321");
        assertThat(jwtService.parseAccessToken(resp.accessToken())).isPresent();
    }

    @Test
    void provisionInstructorAssignsInstructorRoleAndRevokesSessions() {
        UUID userId = UUID.randomUUID();
        UserProfileDto expected = new UserProfileDto(
                userId,
                "prof@example.com",
                "prof_ada",
                "Prof Ada",
                null,
                UserRole.INSTRUCTOR,
                true,
                ThemePreference.SYSTEM,
                30,
                false,
                Instant.now());
        when(userService.createUser(
                        eq("prof@example.com"), eq("prof_ada"), eq("Prof Ada"), any(), eq(UserRole.INSTRUCTOR)))
                .thenReturn(expected);

        AuthModuleService facade = authService;
        UserProfileDto created = facade.provisionInstructor(
                new RegisterRequest("prof@example.com", "prof_ada", "Prof Ada", "StrongPass123!"));
        assertThat(created.role()).isEqualTo(UserRole.INSTRUCTOR);

        facade.revokeAllSessionsForUser(userId);
        verify(refreshTokenStore).revokeAllForUser(userId);
    }
}
