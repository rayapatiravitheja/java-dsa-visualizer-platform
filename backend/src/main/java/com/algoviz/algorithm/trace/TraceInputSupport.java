package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.List;

public final class TraceInputSupport {

    private TraceInputSupport() {}

    public static int[] extractArray(AlgorithmModuleService.TraceRequest request, List<Integer> defaults, int maxSize) {
        List<Integer> list = (request != null && request.arrayInput() != null) ? request.arrayInput() : defaults;
        if (list == null || list.isEmpty()) {
            throw ApiException.badRequest("INVALID_TRACE_INPUT", "Input array must contain at least 1 element");
        }
        if (list.size() > maxSize) {
            throw ApiException.badRequest(
                    "TRACE_INPUT_TOO_LARGE", "Input array cannot exceed " + maxSize + " elements");
        }
        int[] result = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Integer v = list.get(i);
            if (v == null) {
                throw ApiException.badRequest("INVALID_TRACE_INPUT", "Array elements cannot be null");
            }
            result[i] = v;
        }
        return result;
    }

    public static List<Integer> allIndices(int n) {
        return indexRange(0, n - 1);
    }

    public static List<Integer> indexRange(int startInclusive, int endInclusive) {
        if (endInclusive < startInclusive) {
            return List.of();
        }
        List<Integer> indices = new ArrayList<>(endInclusive - startInclusive + 1);
        for (int i = startInclusive; i <= endInclusive; i++) {
            indices.add(i);
        }
        return indices;
    }
}
