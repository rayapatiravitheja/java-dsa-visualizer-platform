package com.algoviz.user.service;

import com.algoviz.core.exception.ApiException;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.user.api.UpdateProfileRequest;
import com.algoviz.user.api.UserModuleService;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.UserEntity;
import com.algoviz.user.domain.UserRepository;
import com.algoviz.user.domain.UserRole;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserModuleServiceImpl implements UserModuleService {

    private final UserRepository userRepository;

    public UserModuleServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public UserProfileDto createUser(
            String email, String username, String displayName, String passwordHash, UserRole role) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String normalizedUsername = username.trim();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw ApiException.conflict("EMAIL_EXISTS", "Email is already registered");
        }
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw ApiException.conflict("USERNAME_EXISTS", "Username is already taken");
        }
        UserEntity entity = new UserEntity();
        entity.setEmail(normalizedEmail);
        entity.setUsername(normalizedUsername);
        entity.setDisplayName(displayName.trim());
        entity.setPasswordHash(passwordHash);
        entity.setRole(role);
        entity.setActive(true);
        return UserProfileDto.from(userRepository.save(entity));
    }

    @Override
    public Optional<AuthUserRecord> findAuthByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String trimmed = identifier.trim();
        Optional<UserEntity> found = trimmed.contains("@")
                ? userRepository.findByEmailIgnoreCase(trimmed.toLowerCase(Locale.ROOT))
                : userRepository.findByUsernameIgnoreCase(trimmed);
        return found.map(u ->
                new AuthUserRecord(u.getId(), u.getEmail(), u.getUsername(), u.getPasswordHash(), u.getRole(), u.isActive()));
    }

    @Override
    public UserProfileDto getProfile(UUID userId) {
        return UserProfileDto.from(loadUser(userId));
    }

    @Override
    @Transactional
    public UserProfileDto updateProfile(UUID userId, UpdateProfileRequest request) {
        UserEntity user = loadUser(userId);
        if (request.displayName() != null && !request.displayName().isBlank()) {
            user.setDisplayName(request.displayName().trim());
        }
        if (request.bio() != null) {
            user.setBio(request.bio().trim());
        }
        if (request.themePreference() != null) {
            user.setThemePreference(request.themePreference());
        }
        if (request.dailyGoalMinutes() != null) {
            user.setDailyGoalMinutes(request.dailyGoalMinutes());
        }
        if (request.leaderboardOptIn() != null) {
            user.setLeaderboardOptIn(request.leaderboardOptIn());
        }
        return UserProfileDto.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public void updatePasswordHash(UUID userId, String newPasswordHash) {
        UserEntity user = loadUser(userId);
        user.setPasswordHash(newPasswordHash);
        userRepository.save(user);
    }

    @Override
    public String getPasswordHash(UUID userId) {
        return loadUser(userId).getPasswordHash();
    }

    @Override
    public PagedResponse<UserProfileDto> searchUsers(UserRole role, Boolean active, String query, Pageable pageable) {
        String normalizedQuery = (query == null || query.isBlank()) ? null : query.trim();
        return PagedResponse.from(
                userRepository.searchUsers(role, active, normalizedQuery, pageable).map(UserProfileDto::from));
    }

    @Override
    @Transactional
    public UserProfileDto updateUserRole(UUID actorAdminId, UUID targetUserId, UserRole newRole) {
        UserEntity target = loadUser(targetUserId);
        if (actorAdminId.equals(targetUserId) && newRole != UserRole.ADMIN) {
            throw ApiException.conflict("SELF_DEMOTION_FORBIDDEN", "Admins cannot demote themselves");
        }
        if (target.getRole() == UserRole.ADMIN
                && newRole != UserRole.ADMIN
                && userRepository.countByRoleAndActiveTrue(UserRole.ADMIN) <= 1) {
            throw ApiException.conflict("LAST_ADMIN_LOCKOUT", "Cannot demote the last active administrator");
        }
        target.setRole(newRole);
        return UserProfileDto.from(userRepository.save(target));
    }

    @Override
    @Transactional
    public UserProfileDto updateUserStatus(UUID actorAdminId, UUID targetUserId, boolean active) {
        UserEntity target = loadUser(targetUserId);
        if (!active && actorAdminId.equals(targetUserId)) {
            throw ApiException.conflict("SELF_SUSPEND_FORBIDDEN", "Admins cannot suspend their own account");
        }
        if (!active
                && target.getRole() == UserRole.ADMIN
                && target.isActive()
                && userRepository.countByRoleAndActiveTrue(UserRole.ADMIN) <= 1) {
            throw ApiException.conflict("LAST_ADMIN_LOCKOUT", "Cannot suspend the last active administrator");
        }
        target.setActive(active);
        return UserProfileDto.from(userRepository.save(target));
    }

    @Override
    public long countStudents() {
        return userRepository.countByRole(UserRole.STUDENT);
    }

    private UserEntity loadUser(UUID userId) {
        return userRepository
                .findById(userId)
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
    }
}
