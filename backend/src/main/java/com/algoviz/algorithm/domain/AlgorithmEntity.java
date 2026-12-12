package com.algoviz.algorithm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "algorithms")
public class AlgorithmEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AlgorithmCategory category;

    @Column(name = "sub_category", length = 100)
    private String subCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority_tier", nullable = false, length = 5)
    private PriorityTier priorityTier;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "time_complexity", nullable = false, length = 100)
    private String timeComplexity;

    @Column(name = "space_complexity", nullable = false, length = 100)
    private String spaceComplexity;

    @Column(name = "reference_java_code", nullable = false, columnDefinition = "TEXT")
    private String referenceJavaCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "default_input_json", nullable = false, columnDefinition = "jsonb")
    private String defaultInputJson;

    @Column(name = "max_input_size", nullable = false)
    private int maxInputSize = 30;

    @Column(name = "is_ds_lab", nullable = false)
    private boolean dsLab = false;

    @Column(name = "trace_supported", nullable = false)
    private boolean traceSupported = false;

    @Column(name = "stable")
    private Boolean stable;

    @Column(name = "java_note", columnDefinition = "TEXT")
    private String javaNote;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    @Column(nullable = false)
    private boolean published = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AlgorithmCategory getCategory() {
        return category;
    }

    public void setCategory(AlgorithmCategory category) {
        this.category = category;
    }

    public String getSubCategory() {
        return subCategory;
    }

    public void setSubCategory(String subCategory) {
        this.subCategory = subCategory;
    }

    public PriorityTier getPriorityTier() {
        return priorityTier;
    }

    public void setPriorityTier(PriorityTier priorityTier) {
        this.priorityTier = priorityTier;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTimeComplexity() {
        return timeComplexity;
    }

    public void setTimeComplexity(String timeComplexity) {
        this.timeComplexity = timeComplexity;
    }

    public String getSpaceComplexity() {
        return spaceComplexity;
    }

    public void setSpaceComplexity(String spaceComplexity) {
        this.spaceComplexity = spaceComplexity;
    }

    public String getReferenceJavaCode() {
        return referenceJavaCode;
    }

    public void setReferenceJavaCode(String referenceJavaCode) {
        this.referenceJavaCode = referenceJavaCode;
    }

    public String getDefaultInputJson() {
        return defaultInputJson;
    }

    public void setDefaultInputJson(String defaultInputJson) {
        this.defaultInputJson = defaultInputJson;
    }

    public int getMaxInputSize() {
        return maxInputSize;
    }

    public void setMaxInputSize(int maxInputSize) {
        this.maxInputSize = maxInputSize;
    }

    public boolean isDsLab() {
        return dsLab;
    }

    public void setDsLab(boolean dsLab) {
        this.dsLab = dsLab;
    }

    public boolean isTraceSupported() {
        return traceSupported;
    }

    public void setTraceSupported(boolean traceSupported) {
        this.traceSupported = traceSupported;
    }

    public Boolean getStable() {
        return stable;
    }

    public void setStable(Boolean stable) {
        this.stable = stable;
    }

    public String getJavaNote() {
        return javaNote;
    }

    public void setJavaNote(String javaNote) {
        this.javaNote = javaNote;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }
}
