package com.algoviz.core.security;

import java.util.UUID;

public record AuthPrincipal(UUID userId, String username, String role) {}
