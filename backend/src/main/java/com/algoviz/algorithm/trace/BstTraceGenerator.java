package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

@Component
public class BstTraceGenerator implements TraceGenerator {

    public static final String CODE = """
            Node insert(Node root, int val) {
                if (root == null) return new Node(val);
                if (val < root.val) {
                    root.left = insert(root.left, val);
                } else if (val > root.val) {
                    root.right = insert(root.right, val);
                }
                return root;
            }
            boolean search(Node root, int target) {
                while (root != null) {
                    if (target == root.val) return true;
                    root = target < root.val ? root.left : root.right;
                }
                return false;
            }
            Node delete(Node root, int key) { /* replace with inorder successor */ return root; }""";

    private static final class TreeNode {
        final int val;
        TreeNode left;
        TreeNode right;

        TreeNode(int val) {
            this.val = val;
        }
    }

    private static final class TreeHolder {
        TreeNode root;
    }

    @Override
    public String slug() {
        return "bst";
    }

    @Override
    public String name() {
        return "Binary Search Tree (BST)";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.TREE;
    }

    @Override
    public String subCategory() {
        return "6.2 Binary Search Tree (BST)";
    }

    @Override
    public int displayOrder() {
        return 14;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P1;
    }

    @Override
    public String description() {
        return "Ordered binary tree maintaining left < root < right invariants.";
    }

    @Override
    public String timeComplexity() {
        return "O(h) insert/search";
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
        return Map.of("arrayInput", List.of(50, 30, 70, 20, 40, 60, 80));
    }

    @Override
    public boolean isDsLab() {
        return true;
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] values = TraceInputSupport.extractArray(request, List.of(50, 30, 70, 20, 40, 60, 80), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        TreeHolder holder = new TreeHolder();
        for (int v : values) {
            insertRecursive(holder.root, v, child -> holder.root = child, builder, holder);
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                8,
                snapshot(holder.root, null),
                Map.of("nodes", values.length),
                "BST insertion trace complete");
        return builder.build();
    }

    public static List<AlgorithmModuleService.TraceStep> insertSingleTrace(List<Integer> existing, int val) {
        TraceBuilder builder = new TraceBuilder(CODE);
        TreeHolder holder = new TreeHolder();
        for (int item : existing) {
            holder.root = insertSilent(holder.root, item);
        }
        insertRecursive(holder.root, val, child -> holder.root = child, builder, holder);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                8,
                snapshot(holder.root, val),
                Map.of("inserted", val),
                "BST insert(" + val + ") complete");
        return builder.build();
    }

    public static List<AlgorithmModuleService.TraceStep> searchTrace(List<Integer> existing, int target) {
        TraceBuilder builder = new TraceBuilder(CODE);
        TreeNode root = null;
        for (int item : existing) {
            root = insertSilent(root, item);
        }
        TreeNode curr = root;
        while (curr != null) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    12,
                    snapshot(root, curr.val),
                    Map.of("current", curr.val, "target", target),
                    "Compare target " + target + " with node(" + curr.val + ")");
            if (target == curr.val) {
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.FOUND,
                        12,
                        snapshot(root, curr.val),
                        Map.of("found", curr.val),
                        "Found node(" + target + ") in BST");
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.DONE,
                        12,
                        snapshot(root, curr.val),
                        Map.of("found", true),
                        "BST search complete");
                return builder.build();
            }
            curr = target < curr.val ? curr.left : curr.right;
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                15,
                snapshot(root, null),
                Map.of("target", target, "found", false),
                "Target " + target + " not found in BST");
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                15,
                snapshot(root, null),
                Map.of("found", false),
                "BST search complete");
        return builder.build();
    }

    public static List<AlgorithmModuleService.TraceStep> deleteSingleTrace(List<Integer> existing, int target) {
        TraceBuilder builder = new TraceBuilder(CODE);
        TreeNode root = null;
        for (int item : existing) {
            root = insertSilent(root, item);
        }
        TreeNode curr = root;
        boolean exists = false;
        while (curr != null) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    17,
                    snapshot(root, curr.val),
                    Map.of("current", curr.val, "target", target),
                    "Inspect node(" + curr.val + ") looking for " + target);
            if (target == curr.val) {
                exists = true;
                break;
            }
            curr = target < curr.val ? curr.left : curr.right;
        }
        if (exists) {
            root = deleteSilent(root, target);
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    17,
                    snapshot(root, null),
                    Map.of("deleted", target),
                    "Removed node(" + target + ") from BST");
        } else {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    17,
                    snapshot(root, null),
                    Map.of("target", target, "deleted", false),
                    "Node(" + target + ") not found");
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                17,
                snapshot(root, null),
                Map.of("deleted", exists),
                "BST delete complete");
        return builder.build();
    }

    private static TreeNode insertSilent(TreeNode node, int val) {
        if (node == null) {
            return new TreeNode(val);
        }
        if (val < node.val) {
            node.left = insertSilent(node.left, val);
        } else if (val > node.val) {
            node.right = insertSilent(node.right, val);
        }
        return node;
    }

    private static TreeNode deleteSilent(TreeNode node, int key) {
        if (node == null) {
            return null;
        }
        if (key < node.val) {
            node.left = deleteSilent(node.left, key);
        } else if (key > node.val) {
            node.right = deleteSilent(node.right, key);
        } else {
            if (node.left == null) {
                return node.right;
            }
            if (node.right == null) {
                return node.left;
            }
            TreeNode succ = node.right;
            while (succ.left != null) {
                succ = succ.left;
            }
            TreeNode replaced = new TreeNode(succ.val);
            replaced.left = node.left;
            replaced.right = deleteSilent(node.right, succ.val);
            return replaced;
        }
        return node;
    }

    private static void insertRecursive(
            TreeNode node,
            int val,
            Consumer<TreeNode> attach,
            TraceBuilder builder,
            TreeHolder holder) {
        if (node == null) {
            TreeNode created = new TreeNode(val);
            attach.accept(created);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    2,
                    snapshot(holder.root, val),
                    Map.of("inserted", val),
                    "Create leaf node(" + val + ")");
            return;
        }
        builder.incrementComparisons();
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.COMPARE,
                3,
                snapshot(holder.root, node.val),
                Map.of("current", node.val, "val", val),
                "Compare " + val + " with node(" + node.val + ")");
        if (val < node.val) {
            insertRecursive(node.left, val, child -> node.left = child, builder, holder);
        } else if (val > node.val) {
            insertRecursive(node.right, val, child -> node.right = child, builder, holder);
        }
    }

    public static Map<String, Object> snapshot(TreeNode root, Integer activeVal) {
        List<Map<String, Object>> nodes = new ArrayList<>();
        List<Map<String, Object>> edges = new ArrayList<>();
        List<Integer> items = new ArrayList<>();
        traverse(root, nodes, edges, items);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nodes", nodes);
        map.put("edges", edges);
        map.put("items", items);
        if (activeVal != null) {
            map.put("activeNode", activeVal);
        }
        return map;
    }

    private static void traverse(
            TreeNode node,
            List<Map<String, Object>> nodes,
            List<Map<String, Object>> edges,
            List<Integer> items) {
        if (node == null) {
            return;
        }
        items.add(node.val);
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", node.val);
        item.put("val", node.val);
        item.put("left", node.left != null ? node.left.val : null);
        item.put("right", node.right != null ? node.right.val : null);
        nodes.add(item);
        if (node.left != null) {
            edges.add(Map.of("from", node.val, "to", node.left.val, "side", "L"));
            traverse(node.left, nodes, edges, items);
        }
        if (node.right != null) {
            edges.add(Map.of("from", node.val, "to", node.right.val, "side", "R"));
            traverse(node.right, nodes, edges, items);
        }
    }
}
