package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class LinkedListDsTraceGenerator implements TraceGenerator {

    public static final String CODE = """
            class SinglyLinkedList {
                Node head;
                void insertTail(int val) {
                    Node node = new Node(val);
                    if (head == null) { head = node; return; }
                    Node curr = head;
                    while (curr.next != null) curr = curr.next;
                    curr.next = node;
                }
            }""";

    @Override
    public String slug() {
        return "linked-list";
    }

    @Override
    public String name() {
        return "Singly Linked List";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.LINKED_LIST;
    }

    @Override
    public int displayOrder() {
        return 2;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Node chain connected via next pointers supporting head/tail insertion and deletion.";
    }

    @Override
    public String timeComplexity() {
        return "O(1) head, O(n) tail/search";
    }

    @Override
    public String spaceComplexity() {
        return "O(n)";
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("arrayInput", List.of(12, 25, 37, 49));
    }

    @Override
    public boolean isDsLab() {
        return true;
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] values = TraceInputSupport.extractArray(request, List.of(12, 25, 37, 49), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        List<Integer> nodes = new ArrayList<>();
        for (int v : values) {
            nodes.add(v);
            int line = nodes.size() == 1 ? 5 : 8;
            Map<String, Object> snap = new LinkedHashMap<>();
            snap.put("items", List.copyOf(nodes));
            snap.put("activeIndex", nodes.size() - 1);
            snap.put("head", 0);
            snap.put("tail", nodes.size() - 1);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    line,
                    snap,
                    Map.of("val", v, "length", nodes.size()),
                    "Append node(" + v + ") to linked list");
        }
        Map<String, Object> doneSnap = new LinkedHashMap<>();
        doneSnap.put("items", List.copyOf(nodes));
        doneSnap.put("head", nodes.isEmpty() ? null : 0);
        doneSnap.put("tail", nodes.isEmpty() ? null : nodes.size() - 1);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                10,
                doneSnap,
                Map.of("length", nodes.size()),
                "Linked List construction complete");
        return builder.build();
    }
}
