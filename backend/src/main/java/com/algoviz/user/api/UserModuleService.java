package com.algoviz.user.api;

import com.algoviz.core.web.PagedResponse;
import com.algoviz.user.domain.UserRole;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface UserModuleService {

    record AuthUserRecord(
            UUID id, String email, String username, String passwordHash, UserRole role, boolean active) {}

    UserProfileDto createUser(
            String email, String username, String displayName, String passwordHash, UserRole role);

    Optional<AuthUserRecord> findAuthByIdentifier(String identifier);

    UserProfileDto getProfile(UUID userId);

    UserProfileDto updateProfile(UUID userId, UpdateProfileRequest request);

    void updatePasswordHash(UUID userId, String newPasswordHash);

    String getPasswordHash(UUID userId);

    PagedResponse<UserProfileDto> searchUsers(UserRole role, Boolean active, String query, Pageable pageable);

    UserProfileDto updateUserRole(UUID actorAdminId, UUID targetUserId, UserRole newRole);

    UserProfileDto updateUserStatus(UUID actorAdminId, UUID targetUserId, boolean active);

    long countStudents();
}
