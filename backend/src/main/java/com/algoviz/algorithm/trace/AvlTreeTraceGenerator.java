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
public class AvlTreeTraceGenerator implements TraceGenerator {

    public static final String CODE = """
            Node insertAvl(Node node, int val) {
                if (node == null) return new Node(val);
                if (val < node.val) node.left = insertAvl(node.left, val);
                else if (val > node.val) node.right = insertAvl(node.right, val);
                node.height = 1 + Math.max(h(node.left), h(node.right));
                int bf = h(node.left) - h(node.right);
                if (bf > 1 && val < node.left.val) return rotateRight(node);
                if (bf < -1 && val > node.right.val) return rotateLeft(node);
                if (bf > 1 && val > node.left.val) {
                    node.left = rotateLeft(node.left); return rotateRight(node);
                }
                if (bf < -1 && val < node.right.val) {
                    node.right = rotateRight(node.right); return rotateLeft(node);
                }
                return node;
            }
            boolean search(Node r, int k) { return r != null && (r.val == k || search(k < r.val ? r.left : r.right, k)); }
            Node deleteAndBalance(Node r, int k) { /* remove & rebalance */ return r; }""";

    public static final class AvlNode {
        int val;
        int height = 1;
        AvlNode left;
        AvlNode right;

        AvlNode(int val) {
            this.val = val;
        }
    }

    private static final class TreeHolder {
        AvlNode root;
    }

    @Override
    public String slug() {
        return "avl";
    }

    @Override
    public String name() {
        return "AVL Balanced Tree";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.TREE;
    }

    @Override
    public String subCategory() {
        return "6.3 Advanced Trees";
    }

    @Override
    public int displayOrder() {
        return 21;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P2;
    }

    @Override
    public String description() {
        return "Self-balancing binary search tree preserving height balance [-1, 1] via LL/RR/LR/RL rotations.";
    }

    @Override
    public String timeComplexity() {
        return "O(log n) insert/search/delete";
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
        return Map.of("arrayInput", List.of(10, 20, 30, 40, 50, 25));
    }

    @Override
    public boolean isDsLab() {
        return true;
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int[] values = TraceInputSupport.extractArray(request, List.of(10, 20, 30, 40, 50, 25), maxInputSize());
        TraceBuilder builder = new TraceBuilder(CODE);
        TreeHolder holder = new TreeHolder();
        for (int val : values) {
            insertRecursive(holder.root, val, n -> holder.root = n, builder, holder);
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                15,
                snapshot(holder.root, null, null),
                Map.of("nodes", collectItems(holder.root).size(), "height", height(holder.root)),
                "AVL tree construction complete");
        return builder.build();
    }

    public static List<AlgorithmModuleService.TraceStep> insertSingleTrace(List<Integer> existing, int val) {
        TraceBuilder builder = new TraceBuilder(CODE);
        TreeHolder holder = new TreeHolder();
        for (int item : existing) {
            holder.root = insertSilent(holder.root, item);
        }
        insertRecursive(holder.root, val, n -> holder.root = n, builder, holder);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                15,
                snapshot(holder.root, val, null),
                Map.of("inserted", val, "height", height(holder.root)),
                "AVL insert(" + val + ") complete");
        return builder.build();
    }

    public static List<AlgorithmModuleService.TraceStep> searchTrace(List<Integer> existing, int target) {
        TraceBuilder builder = new TraceBuilder(CODE);
        AvlNode root = null;
        for (int item : existing) {
            root = insertSilent(root, item);
        }
        AvlNode curr = root;
        while (curr != null) {
            builder.incrementComparisons();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    17,
                    snapshot(root, curr.val, null),
                    Map.of("current", curr.val, "target", target),
                    "Compare target " + target + " with node(" + curr.val + ")");
            if (target == curr.val) {
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.FOUND,
                        17,
                        snapshot(root, curr.val, null),
                        Map.of("found", curr.val),
                        "Found node(" + target + ") in AVL tree");
                builder.addStep(
                        AlgorithmModuleService.TraceOperationType.DONE,
                        17,
                        snapshot(root, curr.val, null),
                        Map.of("found", true),
                        "AVL search complete");
                return builder.build();
            }
            curr = target < curr.val ? curr.left : curr.right;
        }
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                17,
                snapshot(root, null, null),
                Map.of("target", target, "found", false),
                "Target " + target + " not found in AVL tree");
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                17,
                snapshot(root, null, null),
                Map.of("found", false),
                "AVL search complete");
        return builder.build();
    }

    public static List<AlgorithmModuleService.TraceStep> deleteSingleTrace(List<Integer> existing, int target) {
        TraceBuilder builder = new TraceBuilder(CODE);
        AvlNode root = null;
        List<Integer> remaining = new ArrayList<>();
        boolean found = false;
        for (int item : existing) {
            if (item == target && !found) {
                found = true;
                continue;
            }
            remaining.add(item);
        }
        for (int item : remaining) {
            root = insertSilent(root, item);
        }
        builder.addStep(
                found
                        ? AlgorithmModuleService.TraceOperationType.ASSIGN
                        : AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                18,
                snapshot(root, null, null),
                Map.of("target", target, "deleted", found),
                found ? "Deleted " + target + " and preserved AVL balance" : "Value " + target + " not found");
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                18,
                snapshot(root, null, null),
                Map.of("height", height(root)),
                "AVL delete complete");
        return builder.build();
    }

    private static AvlNode insertSilent(AvlNode node, int val) {
        if (node == null) {
            return new AvlNode(val);
        }
        if (val < node.val) {
            node.left = insertSilent(node.left, val);
        } else if (val > node.val) {
            node.right = insertSilent(node.right, val);
        } else {
            return node;
        }
        updateHeight(node);
        int bf = balanceFactor(node);
        if (bf > 1 && val < node.left.val) {
            return rotateRight(node);
        }
        if (bf < -1 && val > node.right.val) {
            return rotateLeft(node);
        }
        if (bf > 1 && val > node.left.val) {
            node.left = rotateLeft(node.left);
            return rotateRight(node);
        }
        if (bf < -1 && val < node.right.val) {
            node.right = rotateRight(node.right);
            return rotateLeft(node);
        }
        return node;
    }

    private static void insertRecursive(
            AvlNode node,
            int val,
            Consumer<AvlNode> attach,
            TraceBuilder builder,
            TreeHolder holder) {
        if (node == null) {
            AvlNode created = new AvlNode(val);
            attach.accept(created);
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    2,
                    snapshot(holder.root, val, null),
                    Map.of("inserted", val),
                    "Insert AVL node(" + val + ")");
            return;
        }
        builder.incrementComparisons();
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.COMPARE,
                val < node.val ? 3 : 4,
                snapshot(holder.root, node.val, null),
                Map.of("current", node.val, "val", val),
                "Compare " + val + " with node(" + node.val + ")");
        if (val < node.val) {
            insertRecursive(node.left, val, child -> node.left = child, builder, holder);
        } else if (val > node.val) {
            insertRecursive(node.right, val, child -> node.right = child, builder, holder);
        } else {
            return;
        }

        updateHeight(node);
        int bf = balanceFactor(node);
        if (bf > 1 && node.left != null && val < node.left.val) {
            AvlNode rotated = rotateRight(node);
            attach.accept(rotated);
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ROTATE,
                    7,
                    snapshot(holder.root, rotated.val, "LL"),
                    Map.of("rotation", "LL (Right)", "pivot", rotated.val, "bf", bf),
                    "LL imbalance (bf=" + bf + ") at " + node.val + ": rotate right -> " + rotated.val);
        } else if (bf < -1 && node.right != null && val > node.right.val) {
            AvlNode rotated = rotateLeft(node);
            attach.accept(rotated);
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ROTATE,
                    8,
                    snapshot(holder.root, rotated.val, "RR"),
                    Map.of("rotation", "RR (Left)", "pivot", rotated.val, "bf", bf),
                    "RR imbalance (bf=" + bf + ") at " + node.val + ": rotate left -> " + rotated.val);
        } else if (bf > 1 && node.left != null && val > node.left.val) {
            node.left = rotateLeft(node.left);
            AvlNode rotated = rotateRight(node);
            attach.accept(rotated);
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ROTATE,
                    10,
                    snapshot(holder.root, rotated.val, "LR"),
                    Map.of("rotation", "LR (Left-Right)", "pivot", rotated.val, "bf", bf),
                    "LR imbalance (bf=" + bf + ") at " + node.val + ": double rotate -> " + rotated.val);
        } else if (bf < -1 && node.right != null && val < node.right.val) {
            node.right = rotateRight(node.right);
            AvlNode rotated = rotateLeft(node);
            attach.accept(rotated);
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ROTATE,
                    13,
                    snapshot(holder.root, rotated.val, "RL"),
                    Map.of("rotation", "RL (Right-Left)", "pivot", rotated.val, "bf", bf),
                    "RL imbalance (bf=" + bf + ") at " + node.val + ": double rotate -> " + rotated.val);
        }
    }

    private static AvlNode rotateRight(AvlNode y) {
        AvlNode x = y.left;
        AvlNode t2 = x.right;
        x.right = y;
        y.left = t2;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    private static AvlNode rotateLeft(AvlNode x) {
        AvlNode y = x.right;
        AvlNode t2 = y.left;
        y.left = x;
        x.right = t2;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    private static int height(AvlNode n) {
        return n == null ? 0 : n.height;
    }

    private static void updateHeight(AvlNode n) {
        n.height = 1 + Math.max(height(n.left), height(n.right));
    }

    private static int balanceFactor(AvlNode n) {
        return n == null ? 0 : height(n.left) - height(n.right);
    }

    public static Map<String, Object> snapshot(AvlNode root, Integer activeVal, String rotation) {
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
        if (rotation != null) {
            map.put("rotation", rotation);
        }
        return map;
    }

    private static List<Integer> collectItems(AvlNode root) {
        List<Integer> items = new ArrayList<>();
        traverse(root, new ArrayList<>(), new ArrayList<>(), items);
        return items;
    }

    private static void traverse(
            AvlNode node,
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
        item.put("height", node.height);
        item.put("balance", balanceFactor(node));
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
