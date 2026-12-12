package com.algoviz.ai.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ai_usage_logs")
public class AiUsageLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AiTutorMode mode;

    @Column(name = "lesson_id")
    private UUID lessonId;

    @Column(name = "challenge_id")
    private UUID challengeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_used", nullable = false, length = 20)
    private AiProviderUsed providerUsed;

    @Column(name = "tokens_estimated", nullable = false)
    private int tokensEstimated = 0;

    @Column(name = "latency_ms", nullable = false)
    private int latencyMs = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AiLogStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public AiTutorMode getMode() {
        return mode;
    }

    public void setMode(AiTutorMode mode) {
        this.mode = mode;
    }

    public UUID getLessonId() {
        return lessonId;
    }

    public void setLessonId(UUID lessonId) {
        this.lessonId = lessonId;
    }

    public UUID getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(UUID challengeId) {
        this.challengeId = challengeId;
    }

    public AiProviderUsed getProviderUsed() {
        return providerUsed;
    }

    public void setProviderUsed(AiProviderUsed providerUsed) {
        this.providerUsed = providerUsed;
    }

    public int getTokensEstimated() {
        return tokensEstimated;
    }

    public void setTokensEstimated(int tokensEstimated) {
        this.tokensEstimated = tokensEstimated;
    }

    public int getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(int latencyMs) {
        this.latencyMs = latencyMs;
    }

    public AiLogStatus getStatus() {
        return status;
    }

    public void setStatus(AiLogStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
