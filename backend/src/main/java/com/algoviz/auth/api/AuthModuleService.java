package com.algoviz.auth.api;

import com.algoviz.user.api.UserProfileDto;
import java.util.UUID;

public interface AuthModuleService {

    UserProfileDto provisionInstructor(RegisterRequest request);

    void revokeAllSessionsForUser(UUID userId);
}
