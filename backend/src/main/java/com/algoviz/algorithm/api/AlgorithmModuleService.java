package com.algoviz.algorithm.api;

import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public interface AlgorithmModuleService {

    enum TraceOperationType {
        COMPARE,
        SWAP,
        ASSIGN,
        HIGHLIGHT,
        VISIT,
        ENQUEUE,
        DEQUEUE,
        ROTATE,
        FOUND,
        NOT_FOUND,
        DONE
    }

    enum DsOperation {
        PUSH,
        POP,
        ENQUEUE,
        DEQUEUE,
        INSERT_HEAD,
        INSERT_TAIL,
        DELETE_VALUE,
        INSERT_NODE,
        EXTRACT_ROOT,
        SEARCH
    }

    record AlgorithmSummary(
            String slug,
            String name,
            AlgorithmCategory category,
            String subCategory,
            PriorityTier priorityTier,
            String timeComplexity,
            String spaceComplexity,
            boolean isDsLab,
            boolean traceSupported,
            Boolean stable,
            int displayOrder) {}

    record AlgorithmDetailResponse(
            String slug,
            String name,
            AlgorithmCategory category,
            String subCategory,
            PriorityTier priorityTier,
            String description,
            String timeComplexity,
            String spaceComplexity,
            String referenceJavaCode,
            Map<String, Object> defaultInput,
            int maxInputSize,
            boolean isDsLab,
            boolean traceSupported,
            Boolean stable,
            String javaNote,
            int displayOrder) {}

    record TraceRequest(
            @Size(min = 1, max = 30) List<@NotNull @Min(-9999) @Max(9999) Integer> arrayInput,
            Integer targetValue,
            Map<String, Object> graphInput,
            @Size(max = 64) String textInput,
            @Size(max = 32) String patternInput,
            @Size(min = 1, max = 30) List<@NotNull @Min(0) @Max(9999) Integer> valuesInput) {

        public TraceRequest(
                List<Integer> arrayInput,
                Integer targetValue,
                Map<String, Object> graphInput) {
            this(arrayInput, targetValue, graphInput, null, null, null);
        }
    }

    record DsLabOperationRequest(
            @NotNull DsOperation operation, Integer value, Map<String, Object> currentState) {}

    record TraceMetrics(int comparisons, int swaps, int steps) {}

    record TraceStep(
            int stepIndex,
            TraceOperationType operationType,
            int activeLine,
            Map<String, Object> stateSnapshot,
            Map<String, Object> variables,
            String explanation,
            TraceMetrics metrics) {}

    record TraceResponse(String algorithmSlug, String referenceJavaCode, int totalSteps, List<TraceStep> steps) {}

    List<AlgorithmSummary> listAlgorithms(AlgorithmCategory category, Boolean isDsLab, PriorityTier priorityTier);

    AlgorithmDetailResponse getAlgorithm(String slug);

    TraceResponse generateTrace(String slug, TraceRequest request);

    TraceResponse executeDsOperation(String structure, DsLabOperationRequest request);

    void upsertSeedAlgorithms();
}
