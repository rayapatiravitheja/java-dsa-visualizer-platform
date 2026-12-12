package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.List;
import java.util.Map;

public interface TraceGenerator {

    String slug();

    String name();

    AlgorithmCategory category();

    PriorityTier priorityTier();

    String description();

    String timeComplexity();

    String spaceComplexity();

    String referenceJavaCode();

    Map<String, Object> defaultInput();

    default int maxInputSize() {
        return 30;
    }

    default boolean isDsLab() {
        return false;
    }

    default String subCategory() {
        return null;
    }

    default Boolean stable() {
        return null;
    }

    default String javaNote() {
        return null;
    }

    default int displayOrder() {
        return 0;
    }

    List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request);
}
