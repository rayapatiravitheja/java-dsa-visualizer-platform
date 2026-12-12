package com.algoviz.core.web;

import java.time.Instant;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    public record HealthStatusResponse(String status, Instant timestamp) {
    }

    @GetMapping
    public ResponseEntity<HealthStatusResponse> getHealth() {
        return ResponseEntity.ok(new HealthStatusResponse("UP", Instant.now()));
    }
}
