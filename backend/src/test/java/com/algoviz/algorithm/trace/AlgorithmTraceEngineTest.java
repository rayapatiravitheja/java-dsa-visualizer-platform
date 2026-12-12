package com.algoviz.algorithm.trace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.core.exception.ApiException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AlgorithmTraceEngineTest {

    private final List<TraceGenerator> allGenerators = List.of(
            new BubbleSortTraceGenerator(),
            new SelectionSortTraceGenerator(),
            new InsertionSortTraceGenerator(),
            new MergeSortTraceGenerator(),
            new QuickSortTraceGenerator(),
            new LinearSearchTraceGenerator(),
            new BinarySearchTraceGenerator(),
            new StackDsTraceGenerator(),
            new QueueDsTraceGenerator(),
            new LinkedListDsTraceGenerator(),
            new BstTraceGenerator(),
            new HeapTraceGenerator(),
            new BfsTraceGenerator(),
            new DfsTraceGenerator(),
            new AvlTreeTraceGenerator(),
            new DijkstraTraceGenerator());

    @Test
    void everyAlgorithmProducesValidActiveLinesAndEndsWithDone() {
        for (TraceGenerator gen : allGenerators) {
            int maxLine = gen.referenceJavaCode().split("\n", -1).length;
            List<AlgorithmModuleService.TraceStep> steps = gen.generate(null);
            assertThat(steps).as("Trace for %s", gen.slug()).isNotEmpty();
            assertThat(steps.get(steps.size() - 1).operationType())
                    .isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
            for (AlgorithmModuleService.TraceStep step : steps) {
                assertThat(step.activeLine())
                        .as("activeLine for %s", gen.slug())
                        .isBetween(1, maxLine);
            }
        }
    }

    @Test
    void bubbleSortHandlesSingleElementDuplicatesAndRejectsEmptyOrOversizedInputs() {
        BubbleSortTraceGenerator bubble = new BubbleSortTraceGenerator();

        List<AlgorithmModuleService.TraceStep> single =
                bubble.generate(new AlgorithmModuleService.TraceRequest(List.of(42), null, null));
        assertThat(single.get(single.size() - 1).stateSnapshot().get("array")).isEqualTo(List.of(42));

        List<AlgorithmModuleService.TraceStep> dupes =
                bubble.generate(new AlgorithmModuleService.TraceRequest(List.of(3, 1, 3, 2, 1), null, null));
        assertThat(dupes.get(dupes.size() - 1).stateSnapshot().get("array"))
                .isEqualTo(List.of(1, 1, 2, 3, 3));

        assertThatThrownBy(() -> bubble.generate(new AlgorithmModuleService.TraceRequest(List.of(), null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        List<Integer> tooLarge = java.util.Collections.nCopies(31, 5);
        assertThatThrownBy(() -> bubble.generate(new AlgorithmModuleService.TraceRequest(tooLarge, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void dsLabEngineHandlesStackPushPopAndUnderflow() {
        DsLabEngine lab = new DsLabEngine();
        AlgorithmModuleService.TraceResponse pushed = lab.execute(
                "stack",
                new AlgorithmModuleService.DsLabOperationRequest(
                        AlgorithmModuleService.DsOperation.PUSH, 99, Map.of("items", List.of(10))));
        assertThat(pushed.steps().get(0).stateSnapshot().get("items")).isEqualTo(List.of(10, 99));

        assertThatThrownBy(() -> lab.execute(
                        "stack",
                        new AlgorithmModuleService.DsLabOperationRequest(
                                AlgorithmModuleService.DsOperation.POP, null, Map.of("items", List.of()))))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void avlTreeRotatesToMaintainBalanceOnAscendingInput() {
        AvlTreeTraceGenerator avl = new AvlTreeTraceGenerator();
        List<AlgorithmModuleService.TraceStep> steps =
                avl.generate(new AlgorithmModuleService.TraceRequest(List.of(10, 20, 30), null, null));

        assertThat(steps)
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.ROTATE);
        Map<String, Object> finalSnapshot = steps.get(steps.size() - 1).stateSnapshot();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> nodes = (List<Map<String, Object>>) finalSnapshot.get("nodes");
        assertThat(nodes).hasSize(3);
        Map<String, Object> rootNode = nodes.get(0);
        assertThat(rootNode.get("id")).isEqualTo(20);
        for (Map<String, Object> node : nodes) {
            int balance = ((Number) node.get("balance")).intValue();
            assertThat(balance).isBetween(-1, 1);
        }
    }

    @Test
    void dijkstraComputesShortestDistancesAndRejectsNegativeWeight() {
        DijkstraTraceGenerator dijkstra = new DijkstraTraceGenerator();
        List<AlgorithmModuleService.TraceStep> steps = dijkstra.generate(null);
        Map<String, Object> finalSnapshot = steps.get(steps.size() - 1).stateSnapshot();
        @SuppressWarnings("unchecked")
        Map<Integer, Integer> distances = (Map<Integer, Integer>) finalSnapshot.get("distances");
        assertThat(distances).containsEntry(0, 0).containsEntry(1, 3).containsEntry(2, 1).containsEntry(3, 4);

        AlgorithmModuleService.TraceRequest negativeWeightReq = new AlgorithmModuleService.TraceRequest(
                null,
                null,
                Map.of("start", 0, "edges", List.of(List.of(0, 1, -2))));
        assertThatThrownBy(() -> dijkstra.generate(negativeWeightReq))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void dsLabSupportsBstSearchAvlRotationAndHeapExtractRoot() {
        DsLabEngine lab = new DsLabEngine();

        AlgorithmModuleService.TraceResponse bstSearch = lab.execute(
                "bst",
                new AlgorithmModuleService.DsLabOperationRequest(
                        AlgorithmModuleService.DsOperation.SEARCH,
                        40,
                        Map.of("items", List.of(50, 30, 70, 40))));
        assertThat(bstSearch.steps())
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.FOUND);

        AlgorithmModuleService.TraceResponse avlInsert = lab.execute(
                "avl",
                new AlgorithmModuleService.DsLabOperationRequest(
                        AlgorithmModuleService.DsOperation.INSERT_NODE,
                        30,
                        Map.of("items", List.of(10, 20))));
        assertThat(avlInsert.algorithmSlug()).isEqualTo("avl");
        assertThat(avlInsert.steps())
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.ROTATE);

        AlgorithmModuleService.TraceResponse heapExtract = lab.execute(
                "heap",
                new AlgorithmModuleService.DsLabOperationRequest(
                        AlgorithmModuleService.DsOperation.EXTRACT_ROOT,
                        null,
                        Map.of("array", List.of(5, 10, 15, 20))));
        @SuppressWarnings("unchecked")
        List<Integer> extractedArray = (List<Integer>)
                heapExtract.steps().get(heapExtract.steps().size() - 1).stateSnapshot().get("array");
        assertThat(extractedArray).containsExactlyInAnyOrder(10, 15, 20);
        assertThat(extractedArray.get(0)).isEqualTo(10);

        AlgorithmModuleService.TraceResponse heapAlias = lab.execute(
                "binary-heap",
                new AlgorithmModuleService.DsLabOperationRequest(
                        AlgorithmModuleService.DsOperation.INSERT_NODE, 3, Map.of("array", List.of(10, 20))));
        @SuppressWarnings("unchecked")
        List<Integer> heapAliasArray = (List<Integer>)
                heapAlias.steps().get(heapAlias.steps().size() - 1).stateSnapshot().get("array");
        assertThat(heapAliasArray.get(0)).isEqualTo(3);
    }

    @Test
    void allSortingGeneratorsSortReverseAndDuplicateInputs() {
        List<TraceGenerator> sorters = List.of(
                new BubbleSortTraceGenerator(),
                new SelectionSortTraceGenerator(),
                new InsertionSortTraceGenerator(),
                new MergeSortTraceGenerator(),
                new QuickSortTraceGenerator());
        List<Integer> input = List.of(9, 4, 7, 4, 1, -3, 8);
        List<Integer> expected = List.of(-3, 1, 4, 4, 7, 8, 9);
        for (TraceGenerator gen : sorters) {
            List<AlgorithmModuleService.TraceStep> steps =
                    gen.generate(new AlgorithmModuleService.TraceRequest(input, null, null));
            assertThat(steps.get(steps.size() - 1).stateSnapshot().get("array"))
                    .as("Sorted result for %s", gen.slug())
                    .isEqualTo(expected);
        }
    }

    @Test
    void binarySearchAndHeapSnapshotProvideExpectedStructures() {
        BinarySearchTraceGenerator binarySearch = new BinarySearchTraceGenerator();
        List<AlgorithmModuleService.TraceStep> foundSteps = binarySearch.generate(
                new AlgorithmModuleService.TraceRequest(List.of(2, 5, 8, 12), 8, null));
        assertThat(foundSteps)
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.FOUND);

        List<AlgorithmModuleService.TraceStep> missSteps = binarySearch.generate(
                new AlgorithmModuleService.TraceRequest(List.of(2, 5, 8, 12), 99, null));
        assertThat(missSteps)
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.NOT_FOUND);

        HeapTraceGenerator heapGen = new HeapTraceGenerator();
        List<AlgorithmModuleService.TraceStep> heapSteps = heapGen.generate(null);
        Map<String, Object> finalHeap = heapSteps.get(heapSteps.size() - 1).stateSnapshot();
        assertThat(finalHeap).containsKeys("array", "nodes", "edges");
    }

    @Test
    void earlierSortingStepsPreserveImmutableSortedIndicesSnapshots() {
        List<Integer> input = List.of(5, 1, 4, 2, 8);
        for (TraceGenerator gen : List.of(
                new BubbleSortTraceGenerator(),
                new SelectionSortTraceGenerator(),
                new QuickSortTraceGenerator())) {
            List<AlgorithmModuleService.TraceStep> steps =
                    gen.generate(new AlgorithmModuleService.TraceRequest(input, null, null));
            assertThat(steps.get(0).stateSnapshot().get("sortedIndices"))
                    .as("Initial sortedIndices for %s should not be mutated by later passes", gen.slug())
                    .isEqualTo(List.of());
        }

        List<AlgorithmModuleService.TraceStep> insertionSteps =
                new InsertionSortTraceGenerator().generate(new AlgorithmModuleService.TraceRequest(input, null, null));
        assertThat(insertionSteps.get(0).stateSnapshot().get("sortedIndices"))
                .isEqualTo(List.of(0));
    }
}
