package com.algoviz.algorithm.trace;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.core.exception.ApiException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class NQueensTraceGenerator implements TraceGenerator {

    private static final int DEFAULT_N = 4;
    private static final int MIN_N = 1;
    private static final int MAX_N = 6;

    private static final String CODE = """
            import java.util.ArrayList;
            import java.util.Arrays;
            import java.util.List;

            public static List<List<String>> solveNQueens(int n) {
                List<List<String>> solutions = new ArrayList<>();
                char[][] board = new char[n][n];
                for (char[] row : board) {
                    Arrays.fill(row, '.');
                }
                placeQueens(0, board, new boolean[n], new boolean[2 * n], new boolean[2 * n], solutions);
                return solutions;
            }

            private static void placeQueens(
                    int row,
                    char[][] board,
                    boolean[] cols,
                    boolean[] diag1,
                    boolean[] diag2,
                    List<List<String>> solutions) {
                int n = board.length;
                if (row == n) {
                    List<String> res = new ArrayList<>(n);
                    for (char[] r : board) {
                        res.add(new String(r));
                    }
                    solutions.add(res);
                    return;
                }
                for (int col = 0; col < n; col++) {
                    int d1 = row - col + n, d2 = row + col;
                    if (cols[col] || diag1[d1] || diag2[d2]) {
                        continue;
                    }
                    board[row][col] = 'Q';
                    cols[col] = diag1[d1] = diag2[d2] = true;
                    placeQueens(row + 1, board, cols, diag1, diag2, solutions);
                    board[row][col] = '.';
                    cols[col] = diag1[d1] = diag2[d2] = false;
                }
            }""";

    @Override
    public String slug() {
        return "n-queens";
    }

    @Override
    public String name() {
        return "N-Queens";
    }

    @Override
    public AlgorithmCategory category() {
        return AlgorithmCategory.BACKTRACKING;
    }

    @Override
    public int displayOrder() {
        return 1;
    }

    @Override
    public PriorityTier priorityTier() {
        return PriorityTier.P0;
    }

    @Override
    public String description() {
        return "Places N queens on an N x N chessboard so no two queens attack each other horizontally, vertically, or diagonally.";
    }

    @Override
    public String timeComplexity() {
        return "O(N!)";
    }

    @Override
    public String spaceComplexity() {
        return "O(N^2)";
    }

    @Override
    public int maxInputSize() {
        return MAX_N;
    }

    @Override
    public String referenceJavaCode() {
        return CODE;
    }

    @Override
    public Map<String, Object> defaultInput() {
        return Map.of("targetValue", DEFAULT_N);
    }

    @Override
    public List<AlgorithmModuleService.TraceStep> generate(AlgorithmModuleService.TraceRequest request) {
        int n = (request != null && request.targetValue() != null) ? request.targetValue() : DEFAULT_N;
        if (n < MIN_N || n > MAX_N) {
            throw ApiException.badRequest(
                    "INVALID_INPUT", "N-Queens board size n must be between " + MIN_N + " and " + MAX_N);
        }

        int[][] board = new int[n][n];
        boolean[] cols = new boolean[n];
        boolean[] diag1 = new boolean[2 * n];
        boolean[] diag2 = new boolean[2 * n];
        SearchState state = new SearchState(n);

        TraceBuilder builder = new TraceBuilder(CODE);
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                7,
                snapshot(board, 0, 0, List.of(), state.solutionsCount),
                Map.of("n", n, "row", 0, "solutionsCount", 0),
                "Initialize empty " + n + "x" + n + " chessboard for N-Queens search");

        placeQueens(0, -1, board, cols, diag1, diag2, state, builder);

        if (state.solutionsCount == 0) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.NOT_FOUND,
                    12,
                    snapshot(board, -1, -1, List.of(), 0),
                    Map.of("n", n, "solutionsCount", 0, "found", false),
                    "No valid N-Queens placement exists for n=" + n);
        }

        int[][] finalBoard = state.firstSolutionBoard != null ? state.firstSolutionBoard : board;
        builder.addStep(
                AlgorithmModuleService.TraceOperationType.DONE,
                12,
                snapshot(finalBoard, -1, -1, List.of(), state.solutionsCount),
                Map.of("n", n, "solutionsCount", state.solutionsCount, "found", state.solutionsCount > 0),
                "N-Queens complete for n=" + n + ": found " + state.solutionsCount + " solution(s)");
        return builder.build();
    }

    private static void placeQueens(
            int row,
            int lastCol,
            int[][] board,
            boolean[] cols,
            boolean[] diag1,
            boolean[] diag2,
            SearchState state,
            TraceBuilder builder) {
        int n = state.n;
        if (row == n) {
            state.solutionsCount++;
            if (state.firstSolutionBoard == null) {
                state.firstSolutionBoard = copyRawBoard(board);
            }
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.FOUND,
                    28,
                    snapshot(board, n - 1, Math.max(0, lastCol), List.of(), state.solutionsCount),
                    Map.of("n", n, "solutionsCount", state.solutionsCount, "action", "FOUND"),
                    "Found N-Queens solution #" + state.solutionsCount);
            return;
        }

        boolean placedAny = false;
        int lastConflictCol = 0;
        List<List<Integer>> lastConflicts = List.of();

        for (int col = 0; col < n; col++) {
            builder.incrementComparisons();
            int d1 = row - col + n;
            int d2 = row + col;
            if (cols[col] || diag1[d1] || diag2[d2]) {
                lastConflictCol = col;
                lastConflicts = findAttackingQueens(board, row, col);
                continue;
            }

            placedAny = true;
            board[row][col] = 1;
            cols[col] = true;
            diag1[d1] = true;
            diag2[d2] = true;
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.ASSIGN,
                    36,
                    snapshot(board, row, col, List.of(), state.solutionsCount),
                    Map.of(
                            "row", row,
                            "col", col,
                            "solutionsCount", state.solutionsCount,
                            "action", "PLACE"),
                    "Place queen at (" + row + ", " + col + ")");

            placeQueens(row + 1, col, board, cols, diag1, diag2, state, builder);

            board[row][col] = 0;
            cols[col] = false;
            diag1[d1] = false;
            diag2[d2] = false;
            builder.incrementSwaps();
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.HIGHLIGHT,
                    39,
                    snapshot(board, row, col, List.of(), state.solutionsCount),
                    Map.of(
                            "row", row,
                            "col", col,
                            "solutionsCount", state.solutionsCount,
                            "action", "BACKTRACK"),
                    "Backtrack: remove queen from (" + row + ", " + col + ")");
        }

        if (!placedAny) {
            builder.addStep(
                    AlgorithmModuleService.TraceOperationType.COMPARE,
                    33,
                    snapshot(board, row, lastConflictCol, lastConflicts, state.solutionsCount),
                    Map.of(
                            "row", row,
                            "col", lastConflictCol,
                            "conflicts", lastConflicts.size(),
                            "solutionsCount", state.solutionsCount,
                            "action", "PRUNE"),
                    "Row " + row + " pruned: all columns conflict with existing queens");
        }
    }

    private static List<List<Integer>> findAttackingQueens(int[][] board, int row, int col) {
        List<List<Integer>> conflicts = new ArrayList<>();
        for (int r = 0; r < row; r++) {
            for (int c = 0; c < board[r].length; c++) {
                if (board[r][c] == 1 && (c == col || Math.abs(row - r) == Math.abs(col - c))) {
                    conflicts.add(List.of(r, c));
                }
            }
        }
        return List.copyOf(conflicts);
    }

    private static int[][] copyRawBoard(int[][] board) {
        int[][] copy = new int[board.length][];
        for (int i = 0; i < board.length; i++) {
            copy[i] = board[i].clone();
        }
        return copy;
    }

    private static Map<String, Object> snapshot(
            int[][] board, int row, int col, List<List<Integer>> conflicts, int solutionsCount) {
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("board", DpGridTraceSupport.copyGrid(board));
        snap.put("row", row);
        snap.put("col", col);
        snap.put("conflicts", DpGridTraceSupport.copyCells(conflicts));
        snap.put("solutionsCount", solutionsCount);
        return Collections.unmodifiableMap(snap);
    }

    private static final class SearchState {
        private final int n;
        private int solutionsCount;
        private int[][] firstSolutionBoard;

        private SearchState(int n) {
            this.n = n;
        }
    }
}
