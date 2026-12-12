package com.algoviz.core.web;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(String code, String message, Instant timestamp, String correlationId, String path,
        List<FieldErrorItem> fieldErrors) {

    public record FieldErrorItem(String field, String reason) {
    }
}
