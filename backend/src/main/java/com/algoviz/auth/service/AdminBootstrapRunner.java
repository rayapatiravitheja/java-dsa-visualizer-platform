package com.algoviz.auth.service;

import com.algoviz.core.config.AppProperties;
import com.algoviz.user.api.UserModuleService;
import com.algoviz.user.domain.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AppProperties properties;
    private final UserModuleService userService;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapRunner(
            AppProperties properties, UserModuleService userService, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (properties.admin() == null || properties.admin().bootstrap() == null) {
            return;
        }
        var cfg = properties.admin().bootstrap();
        if (cfg.email() == null
                || cfg.email().isBlank()
                || cfg.username() == null
                || cfg.username().isBlank()
                || cfg.password() == null
                || cfg.password().isBlank()) {
            return;
        }
        if (userService.findAuthByIdentifier(cfg.email()).isPresent()
                || userService.findAuthByIdentifier(cfg.username()).isPresent()) {
            return;
        }
        userService.createUser(
                cfg.email(), cfg.username(), "Platform Administrator", passwordEncoder.encode(cfg.password()), UserRole.ADMIN);
        log.info("Bootstrapped initial ADMIN account ({})", cfg.username());
    }
}
