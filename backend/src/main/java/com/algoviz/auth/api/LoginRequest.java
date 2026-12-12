package com.algoviz.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(min = 3, max = 255) String identifier,
        @NotBlank @Size(min = 1, max = 128) String password) {}
