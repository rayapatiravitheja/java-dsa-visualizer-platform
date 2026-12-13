package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StringTraceSupport {

    public static final String DEFAULT_TEXT = "ababcabcabababd";
    public static final String DEFAULT_PATTERN = "ababd";
    public static final int MAX_TEXT_LENGTH = 64;
    public static final int MAX_PATTERN_LENGTH = 32;

    private StringTraceSupport() {}

    public static String extractText(AlgorithmModuleService.TraceRequest request) {
        return extractText(request, DEFAULT_TEXT, MAX_TEXT_LENGTH);
    }

    public static String extractText(
            AlgorithmModuleService.TraceRequest request, String defaultText, int maxLength) {
        if (request == null || request.textInput() == null) {
            return defaultText;
        }
        String trimmed = request.textInput().trim();
        if (trimmed.isEmpty()) {
            throw ApiException.badRequest("INVALID_INPUT", "Text input must not be blank");
        }
        if (trimmed.length() > maxLength) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "Text input cannot exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    public static String extractPattern(AlgorithmModuleService.TraceRequest request) {
        return extractPattern(request, DEFAULT_PATTERN, MAX_PATTERN_LENGTH);
    }

    public static String extractPattern(
            AlgorithmModuleService.TraceRequest request, String defaultPattern, int maxLength) {
        if (request == null || request.patternInput() == null) {
            return defaultPattern;
        }
        String trimmed = request.patternInput().trim();
        if (trimmed.isEmpty()) {
            throw ApiException.badRequest("INVALID_INPUT", "Pattern input must not be blank");
        }
        if (trimmed.length() > maxLength) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "Pattern input cannot exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    public static Map<String, Object> defaultInput() {
        return Map.of("textInput", DEFAULT_TEXT, "patternInput", DEFAULT_PATTERN);
    }

    public static List<Integer> copyIntArray(int[] arr) {
        if (arr == null || arr.length == 0) {
            return List.of();
        }
        List<Integer> copy = new ArrayList<>(arr.length);
        for (int value : arr) {
            copy.add(value);
        }
        return List.copyOf(copy);
    }

    public static Map<String, Object> stringSnapshot(
            String text,
            String pattern,
            int textIndex,
            int patternIndex,
            int patternOffset,
            List<Integer> matchedIndices) {
        return stringSnapshot(
                text, pattern, textIndex, patternIndex, patternOffset, matchedIndices, (List<Integer>) null, null);
    }

    public static Map<String, Object> stringSnapshot(
            String text,
            String pattern,
            int textIndex,
            int patternIndex,
            int patternOffset,
            List<Integer> matchedIndices,
            int[] auxArray,
            String auxLabel) {
        return stringSnapshot(
                text,
                pattern,
                textIndex,
                patternIndex,
                patternOffset,
                matchedIndices,
                auxArray != null ? copyIntArray(auxArray) : null,
                auxLabel);
    }

    public static Map<String, Object> stringSnapshot(
            String text,
            String pattern,
            int textIndex,
            int patternIndex,
            int patternOffset,
            List<Integer> matchedIndices,
            List<Integer> auxArray,
            String auxLabel) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("text", text);
        snapshot.put("pattern", pattern);
        snapshot.put("textIndex", textIndex);
        snapshot.put("patternIndex", patternIndex);
        snapshot.put("patternOffset", patternOffset);
        snapshot.put("matchedIndices", matchedIndices != null ? List.copyOf(matchedIndices) : List.of());
        if (auxArray != null) {
            snapshot.put("auxArray", List.copyOf(auxArray));
        }
        if (auxLabel != null && !auxLabel.isBlank()) {
            snapshot.put("auxLabel", auxLabel);
        }
        return Collections.unmodifiableMap(snapshot);
    }
}
