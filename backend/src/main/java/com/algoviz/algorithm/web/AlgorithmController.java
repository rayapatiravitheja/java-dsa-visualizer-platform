package com.algoviz.algorithm.web;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1")
public class AlgorithmController {

    private final AlgorithmModuleService algorithmService;

    public AlgorithmController(AlgorithmModuleService algorithmService) {
        this.algorithmService = algorithmService;
    }

    @GetMapping("/algorithms")
    public List<AlgorithmModuleService.AlgorithmSummary> listAlgorithms(
            @RequestParam(required = false) AlgorithmCategory category,
            @RequestParam(required = false) Boolean isDsLab,
            @RequestParam(required = false) PriorityTier priorityTier) {
        return algorithmService.listAlgorithms(category, isDsLab, priorityTier);
    }

    @GetMapping("/algorithms/{slug}")
    public AlgorithmModuleService.AlgorithmDetailResponse getAlgorithm(
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug) {
        return algorithmService.getAlgorithm(slug);
    }

    @PostMapping("/algorithms/{slug}/trace")
    public AlgorithmModuleService.TraceResponse generateTrace(
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug,
            @Valid @RequestBody AlgorithmModuleService.TraceRequest request) {
        return algorithmService.generateTrace(slug, request);
    }

    @PostMapping("/ds-lab/{structure}/step")
    public AlgorithmModuleService.TraceResponse executeDsLabStep(
            @PathVariable @Pattern(regexp = "^(stack|queue|linked-list|bst|heap|binary-heap|avl)$")
                    String structure,
            @Valid @RequestBody AlgorithmModuleService.DsLabOperationRequest request) {
        return algorithmService.executeDsOperation(structure, request);
    }
}
