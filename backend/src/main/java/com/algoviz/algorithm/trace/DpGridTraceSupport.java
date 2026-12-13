package com.algoviz.algorithm.trace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DpGridTraceSupport {

    private DpGridTraceSupport() {}

    public static List<List<Integer>> copyGrid(int[][] grid) {
        List<List<Integer>> rows = new ArrayList<>(grid.length);
        for (int[] row : grid) {
            List<Integer> copiedRow = new ArrayList<>(row.length);
            for (int cell : row) {
                copiedRow.add(cell);
            }
            rows.add(List.copyOf(copiedRow));
        }
        return List.copyOf(rows);
    }

    public static List<Integer> cell(int row, int col) {
        return List.of(row, col);
    }

    public static List<List<Integer>> copyCells(List<List<Integer>> cells) {
        if (cells == null || cells.isEmpty()) {
            return List.of();
        }
        List<List<Integer>> copied = new ArrayList<>(cells.size());
        for (List<Integer> pair : cells) {
            copied.add(List.copyOf(pair));
        }
        return List.copyOf(copied);
    }

    public static List<String> charLabels(String s) {
        List<String> labels = new ArrayList<>(s.length() + 1);
        labels.add("0");
        for (int i = 0; i < s.length(); i++) {
            labels.add(String.valueOf(s.charAt(i)));
        }
        return List.copyOf(labels);
    }

    public static Map<String, Object> gridSnapshot(
            int[][] grid,
            List<String> rowLabels,
            List<String> colLabels,
            List<Integer> activeCell,
            List<List<Integer>> dependencyCells,
            List<List<Integer>> highlightedCells,
            String mode) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("grid", copyGrid(grid));
        snapshot.put("rowLabels", rowLabels != null ? List.copyOf(rowLabels) : List.of());
        snapshot.put("colLabels", colLabels != null ? List.copyOf(colLabels) : List.of());
        snapshot.put("activeCell", activeCell != null ? List.copyOf(activeCell) : null);
        snapshot.put("dependencyCells", copyCells(dependencyCells));
        snapshot.put("highlightedCells", copyCells(highlightedCells));
        snapshot.put("mode", mode);
        return Collections.unmodifiableMap(snapshot);
    }
}
