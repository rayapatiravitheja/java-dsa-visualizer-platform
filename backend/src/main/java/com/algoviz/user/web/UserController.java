package com.algoviz.user.web;

import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.user.api.UpdateProfileRequest;
import com.algoviz.user.api.UserModuleService;
import com.algoviz.user.api.UserProfileDto;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserController {

    private final UserModuleService userService;

    public UserController(UserModuleService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserProfileDto getMe(@AuthenticationPrincipal AuthPrincipal principal) {
        return userService.getProfile(principal.userId());
    }

    @PatchMapping
    public UserProfileDto updateMe(
            @AuthenticationPrincipal AuthPrincipal principal, @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(principal.userId(), request);
    }
}
