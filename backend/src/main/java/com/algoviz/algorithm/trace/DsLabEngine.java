package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DsLabEngine {

    private static final int MAX_LAB_ITEMS = 20;

    public AlgorithmModuleService.TraceResponse execute(
            String structure, AlgorithmModuleService.DsLabOperationRequest request) {
        List<Integer> items = extractItems(request.currentState());
        if (items.size() >= MAX_LAB_ITEMS && isInsertOp(request.operation())) {
            throw ApiException.badRequest("DS_LAB_FULL", "Data structure capacity (20) reached");
        }
        return switch (structure) {
            case "stack" -> runStack(items, request);
            case "queue" -> runQueue(items, request);
            case "linked-list" -> runLinkedList(items, request);
            case "bst" -> runBst(items, request);
            case "avl" -> runAvl(items, request);
            case "heap", "binary-heap" -> runHeap(items, request);
            default -> throw ApiException.notFound("DS_LAB_NOT_FOUND", "Unsupported DS lab structure: " + structure);
        };
    }

    private AlgorithmModuleService.TraceResponse runStack(
            List<Integer> items, AlgorithmModuleService.DsLabOperationRequest request) {
        TraceBuilder builder = new TraceBuilder(StackDsTraceGenerator.CODE);
        if (request.operation() == AlgorithmModuleService.DsOperation.PUSH) {
            int val = requireValue(request.value());
            items.add(val);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ENQUEUE,
                    5,
                    Map.of("items", List.copyOf(items), "top", items.size() - 1),
                    Map.of("val", val, "top", items.size() - 1),
                    "Push " + val + " onto stack");
        } else if (request.operation() == AlgorithmModuleService.DsOperation.POP) {
            if (items.isEmpty()) {
                throw ApiException.badRequest("STACK_UNDERFLOW", "Cannot pop from an empty stack");
            }
            int popped = items.remove(items.size() - 1);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DEQUEUE,
                    9,
                    Map.of("items", List.copyOf(items), "top", items.size() - 1),
                    Map.of("popped", popped, "top", items.size() - 1),
                    "Pop " + popped + " from stack");
        } else {
            throw ApiException.badRequest("INVALID_OPERATION", "Unsupported operation for stack: " + request.operation());
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                11,
                Map.of("items", List.copyOf(items), "top", items.size() - 1),
                Map.of("size", items.size()),
                "Operation complete");
        return new AlgorithmModuleService.TraceResponse(
                "stack", StackDsTraceGenerator.CODE, builder.build().size(), builder.build());
    }

    private AlgorithmModuleService.TraceResponse runQueue(
            List<Integer> items, AlgorithmModuleService.DsLabOperationRequest request) {
        TraceBuilder builder = new TraceBuilder(QueueDsTraceGenerator.CODE);
        if (request.operation() == AlgorithmModuleService.DsOperation.ENQUEUE) {
            int val = requireValue(request.value());
            items.add(val);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ENQUEUE,
                    4,
                    queueSnapshot(items),
                    Map.of("val", val, "size", items.size()),
                    "Enqueue " + val + " at rear");
        } else if (request.operation() == AlgorithmModuleService.DsOperation.DEQUEUE) {
            if (items.isEmpty()) {
                throw ApiException.badRequest("QUEUE_EMPTY", "Cannot dequeue from an empty queue");
            }
            int removed = items.remove(0);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.DEQUEUE,
                    8,
                    queueSnapshot(items),
                    Map.of("dequeued", removed, "size", items.size()),
                    "Dequeue " + removed + " from front");
        } else {
            throw ApiException.badRequest("INVALID_OPERATION", "Unsupported operation for queue: " + request.operation());
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                10,
                queueSnapshot(items),
                Map.of("size", items.size()),
                "Operation complete");
        return new AlgorithmModuleService.TraceResponse(
                "queue", QueueDsTraceGenerator.CODE, builder.build().size(), builder.build());
    }

    private AlgorithmModuleService.TraceResponse runLinkedList(
            List<Integer> items, AlgorithmModuleService.DsLabOperationRequest request) {
        TraceBuilder builder = new TraceBuilder(LinkedListDsTraceGenerator.CODE);
        switch (request.operation()) {
            case INSERT_HEAD -> {
                int val = requireValue(request.value());
                items.add(0, val);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.ASSIGN,
                        5,
                        linkedListSnapshot(items, 0),
                        Map.of("val", val),
                        "Insert " + val + " at head");
            }
            case INSERT_TAIL -> {
                int val = requireValue(request.value());
                items.add(val);
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.ASSIGN,
                        8,
                        linkedListSnapshot(items, items.size() - 1),
                        Map.of("val", val),
                        "Insert " + val + " at tail");
            }
            case DELETE_VALUE -> {
                int val = requireValue(request.value());
                boolean removed = items.remove(Integer.valueOf(val));
                builder.addStep(
                        removed
                                ? AlgorithmModuleService.TraceOperationType.FOUND
                                : AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                        7,
                        linkedListSnapshot(items, null),
                        Map.of("target", val, "removed", removed),
                        removed ? "Deleted node(" + val + ")" : "Value " + val + " not found");
            }
            default -> throw ApiException.badRequest(
                    "INVALID_OPERATION", "Unsupported operation for linked-list: " + request.operation());
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                10,
                linkedListSnapshot(items, null),
                Map.of("length", items.size()),
                "Operation complete");
        return new AlgorithmModuleService.TraceResponse(
                "linked-list", LinkedListDsTraceGenerator.CODE, builder.build().size(), builder.build());
    }

    private AlgorithmModuleService.TraceResponse runBst(
            List<Integer> items, AlgorithmModuleService.DsLabOperationRequest request) {
        List<AlgorithmModuleService.TraceStep> steps = switch (request.operation()) {
            case INSERT_NODE -> BstTraceGenerator.insertSingleTrace(items, requireValue(request.value()));
            case DELETE_VALUE -> BstTraceGenerator.deleteSingleTrace(items, requireValue(request.value()));
            case SEARCH -> BstTraceGenerator.searchTrace(items, requireValue(request.value()));
            default -> throw ApiException.badRequest(
                    "INVALID_OPERATION", "Unsupported BST operation: " + request.operation());
        };
        return new AlgorithmModuleService.TraceResponse("bst", BstTraceGenerator.CODE, steps.size(), steps);
    }

    private AlgorithmModuleService.TraceResponse runAvl(
            List<Integer> items, AlgorithmModuleService.DsLabOperationRequest request) {
        List<AlgorithmModuleService.TraceStep> steps = switch (request.operation()) {
            case INSERT_NODE -> AvlTreeTraceGenerator.insertSingleTrace(items, requireValue(request.value()));
            case DELETE_VALUE -> AvlTreeTraceGenerator.deleteSingleTrace(items, requireValue(request.value()));
            case SEARCH -> AvlTreeTraceGenerator.searchTrace(items, requireValue(request.value()));
            default -> throw ApiException.badRequest(
                    "INVALID_OPERATION", "Unsupported AVL operation: " + request.operation());
        };
        return new AlgorithmModuleService.TraceResponse("avl", AvlTreeTraceGenerator.CODE, steps.size(), steps);
    }

    private AlgorithmModuleService.TraceResponse runHeap(
            List<Integer> items, AlgorithmModuleService.DsLabOperationRequest request) {
        List<AlgorithmModuleService.TraceStep> steps;
        if (request.operation() == AlgorithmModuleService.DsOperation.INSERT_NODE
                || request.operation() == AlgorithmModuleService.DsOperation.PUSH) {
            steps = HeapTraceGenerator.insertSingleTrace(items, requireValue(request.value()));
        } else if (request.operation() == AlgorithmModuleService.DsOperation.EXTRACT_ROOT) {
            if (items.isEmpty()) {
                throw ApiException.badRequest("HEAP_EMPTY", "Cannot extract from empty heap");
            }
            steps = HeapTraceGenerator.extractRootTrace(items);
        } else {
            throw ApiException.badRequest(
                    "INVALID_OPERATION", "Unsupported heap operation: " + request.operation());
        }
        return new AlgorithmModuleService.TraceResponse("binary-heap", HeapTraceGenerator.CODE, steps.size(), steps);
    }

    private static Map<String, Object> queueSnapshot(List<Integer> items) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("items", List.copyOf(items));
        if (!items.isEmpty()) {
            snapshot.put("front", 0);
            snapshot.put("rear", items.size() - 1);
        }
        return snapshot;
    }

    private static Map<String, Object> linkedListSnapshot(List<Integer> items, Integer activeIndex) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("items", List.copyOf(items));
        if (!items.isEmpty()) {
            snapshot.put("head", 0);
            snapshot.put("tail", items.size() - 1);
        }
        if (activeIndex != null) {
            snapshot.put("activeIndex", activeIndex);
        }
        return snapshot;
    }

    private List<Integer> extractItems(Map<String, Object> state) {
        List<Integer> result = new ArrayList<>();
        if (state == null) {
            return result;
        }
        Object source = state.get("items") != null ? state.get("items") : state.get("array");
        if (source instanceof List<?> raw) {
            for (Object obj : raw) {
                if (obj instanceof Number n) {
                    result.add(n.intValue());
                }
            }
            return result;
        }
        if (state.get("nodes") instanceof List<?> nodes) {
            for (Object obj : nodes) {
                if (obj instanceof Map<?, ?> nodeMap) {
                    Object valObj = nodeMap.get("val") != null ? nodeMap.get("val") : nodeMap.get("id");
                    if (valObj instanceof Number n) {
                        result.add(n.intValue());
                    }
                }
            }
        }
        return result;
    }

    private int requireValue(Integer value) {
        if (value == null) {
            throw ApiException.badRequest("MISSING_VALUE", "Operation value is required");
        }
        return value;
    }

    private boolean isInsertOp(AlgorithmModuleService.DsOperation op) {
        return op == AlgorithmModuleService.DsOperation.PUSH
                || op == AlgorithmModuleService.DsOperation.ENQUEUE
                || op == AlgorithmModuleService.DsOperation.INSERT_HEAD
                || op == AlgorithmModuleService.DsOperation.INSERT_TAIL
                || op == AlgorithmModuleService.DsOperation.INSERT_NODE;
    }
}
