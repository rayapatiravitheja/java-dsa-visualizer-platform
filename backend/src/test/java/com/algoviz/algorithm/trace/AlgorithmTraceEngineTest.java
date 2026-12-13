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
            new DijkstraTraceGenerator(),
            new LowerUpperBoundTraceGenerator(),
            new KadaneTraceGenerator(),
            new MooresVotingTraceGenerator(),
            new DutchNationalFlagTraceGenerator(),
            new TwoPointersTraceGenerator(),
            new SlidingWindowFixedTraceGenerator(),
            new PrefixSumTraceGenerator(),
            new HeapSortTraceGenerator(),
            new CountingSortTraceGenerator(),
            new RadixSortTraceGenerator(),
            new ShellSortTraceGenerator(),
            new FibonacciDpTraceGenerator(),
            new CoinChangeDpTraceGenerator(),
            new SieveOfEratosthenesTraceGenerator(),
            new KmpTraceGenerator(),
            new RabinKarpTraceGenerator(),
            new ZAlgorithmTraceGenerator(),
            new ZeroOneKnapsackTraceGenerator(),
            new LongestCommonSubsequenceTraceGenerator(),
            new EditDistanceTraceGenerator(),
            new NQueensTraceGenerator(),
            new SubsetsTraceGenerator(),
            new PermutationsTraceGenerator());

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
                new QuickSortTraceGenerator(),
                new HeapSortTraceGenerator(),
                new CountingSortTraceGenerator(),
                new RadixSortTraceGenerator(),
                new ShellSortTraceGenerator());
        List<Integer> input = List.of(9, 4, 7, 4, 1, -3, 8);
        List<Integer> expected = List.of(-3, 1, 4, 4, 7, 8, 9);
        for (TraceGenerator gen : sorters) {
            List<AlgorithmModuleService.TraceStep> steps =
                    gen.generate(new AlgorithmModuleService.TraceRequest(input, null, null));
            assertThat(steps.get(steps.size() - 1).stateSnapshot().get("array"))
                    .as("Sorted result for %s", gen.slug())
                    .isEqualTo(expected);
        }

        List<Integer> reverse = List.of(9, 8, 7, 6, 5, 4, 3, 2, 1);
        List<Integer> reverseExpected = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9);
        for (TraceGenerator gen : List.of(
                new HeapSortTraceGenerator(),
                new CountingSortTraceGenerator(),
                new RadixSortTraceGenerator(),
                new ShellSortTraceGenerator())) {
            List<AlgorithmModuleService.TraceStep> steps =
                    gen.generate(new AlgorithmModuleService.TraceRequest(reverse, null, null));
            assertThat(steps.get(steps.size() - 1).stateSnapshot().get("array"))
                    .as("Reverse sorted result for %s", gen.slug())
                    .isEqualTo(reverseExpected);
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

        for (TraceGenerator gen : List.of(
                new HeapSortTraceGenerator(),
                new CountingSortTraceGenerator(),
                new RadixSortTraceGenerator(),
                new ShellSortTraceGenerator())) {
            List<AlgorithmModuleService.TraceStep> steps =
                    gen.generate(new AlgorithmModuleService.TraceRequest(input, null, null));
            assertThat(steps.get(0).stateSnapshot().get("sortedIndices"))
                    .as("Initial sortedIndices for %s should not be mutated by later passes", gen.slug())
                    .isEqualTo(List.of());
        }
    }

    @Test
    void newSortingEdgeCasesHandleNegativeOffsetsAndRangeGuards() {
        CountingSortTraceGenerator counting = new CountingSortTraceGenerator();
        List<AlgorithmModuleService.TraceStep> negSteps =
                counting.generate(new AlgorithmModuleService.TraceRequest(List.of(-5, 3, -1, 0), null, null));
        assertThat(negSteps.get(negSteps.size() - 1).stateSnapshot().get("array"))
                .isEqualTo(List.of(-5, -1, 0, 3));

        assertThatThrownBy(() -> counting.generate(
                        new AlgorithmModuleService.TraceRequest(List.of(0, 1001), null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiEx.getCode()).isEqualTo("INVALID_INPUT");
                });

        RadixSortTraceGenerator radix = new RadixSortTraceGenerator();
        List<AlgorithmModuleService.TraceStep> radixNegSteps = radix.generate(
                new AlgorithmModuleService.TraceRequest(List.of(-170, 45, -75, 0, 802, -2), null, null));
        assertThat(radixNegSteps.get(radixNegSteps.size() - 1).stateSnapshot().get("array"))
                .isEqualTo(List.of(-170, -75, -2, 0, 45, 802));
    }

    @Test
    void newArrayTechniqueGeneratorsComputeExpectedResultsAndValidateInputs() {
        LowerUpperBoundTraceGenerator bounds = new LowerUpperBoundTraceGenerator();
        List<AlgorithmModuleService.TraceStep> boundSteps = bounds.generate(
                new AlgorithmModuleService.TraceRequest(List.of(1, 2, 2, 2, 4, 7), 2, null));
        Map<String, Object> boundVars = boundSteps.get(boundSteps.size() - 1).variables();
        assertThat(boundVars).containsEntry("lowerBound", 1).containsEntry("upperBound", 4);

        List<AlgorithmModuleService.TraceStep> boundAbsent = bounds.generate(
                new AlgorithmModuleService.TraceRequest(List.of(1, 2, 2, 2, 4, 7), 5, null));
        assertThat(boundAbsent)
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.NOT_FOUND);

        KadaneTraceGenerator kadane = new KadaneTraceGenerator();
        List<AlgorithmModuleService.TraceStep> kadaneSteps = kadane.generate(
                new AlgorithmModuleService.TraceRequest(List.of(-2, 1, -3, 4, -1, 2, 1, -5, 4), null, null));
        assertThat(kadaneSteps.get(kadaneSteps.size() - 1).variables()).containsEntry("bestSum", 6);

        MooresVotingTraceGenerator moores = new MooresVotingTraceGenerator();
        List<AlgorithmModuleService.TraceStep> mooresFound = moores.generate(
                new AlgorithmModuleService.TraceRequest(List.of(2, 2, 1, 1, 1, 2, 2), null, null));
        assertThat(mooresFound)
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.FOUND);
        assertThat(mooresFound.get(mooresFound.size() - 1).variables())
                .containsEntry("hasMajority", true)
                .containsEntry("majority", 2);

        List<AlgorithmModuleService.TraceStep> mooresNegativeFound = moores.generate(
                new AlgorithmModuleService.TraceRequest(List.of(-1, -1, 2), null, null));
        assertThat(mooresNegativeFound)
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.FOUND)
                .noneMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.NOT_FOUND);
        assertThat(mooresNegativeFound.get(mooresNegativeFound.size() - 1).variables())
                .containsEntry("hasMajority", true)
                .containsEntry("majority", -1);

        List<AlgorithmModuleService.TraceStep> mooresMissing = moores.generate(
                new AlgorithmModuleService.TraceRequest(List.of(1, 2, 3), null, null));
        assertThat(mooresMissing)
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.NOT_FOUND);
        assertThat(mooresMissing.get(mooresMissing.size() - 1).variables())
                .containsEntry("hasMajority", false)
                .doesNotContainKey("majority");

        DutchNationalFlagTraceGenerator dnf = new DutchNationalFlagTraceGenerator();
        List<AlgorithmModuleService.TraceStep> dnfSteps =
                dnf.generate(new AlgorithmModuleService.TraceRequest(List.of(2, 0, 2, 1, 1, 0), null, null));
        assertThat(dnfSteps.get(dnfSteps.size() - 1).stateSnapshot().get("array"))
                .isEqualTo(List.of(0, 0, 1, 1, 2, 2));
        assertThatThrownBy(() -> dnf.generate(new AlgorithmModuleService.TraceRequest(List.of(0, 3, 1), null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiEx.getCode()).isEqualTo("INVALID_INPUT");
                });

        TwoPointersTraceGenerator twoPointers = new TwoPointersTraceGenerator();
        List<AlgorithmModuleService.TraceStep> twoPtrFound = twoPointers.generate(
                new AlgorithmModuleService.TraceRequest(List.of(1, 2, 4, 6, 8, 9, 14), 13, null));
        assertThat(twoPtrFound).anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.FOUND);
        assertThat(twoPtrFound.get(twoPtrFound.size() - 1).variables())
                .containsEntry("left", 2)
                .containsEntry("right", 5);

        List<AlgorithmModuleService.TraceStep> twoPtrMissing = twoPointers.generate(
                new AlgorithmModuleService.TraceRequest(List.of(1, 2, 4, 9), 100, null));
        assertThat(twoPtrMissing)
                .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.NOT_FOUND);

        SlidingWindowFixedTraceGenerator sliding = new SlidingWindowFixedTraceGenerator();
        List<AlgorithmModuleService.TraceStep> slidingSteps = sliding.generate(
                new AlgorithmModuleService.TraceRequest(List.of(2, 1, 5, 1, 3, 2), 3, null));
        assertThat(slidingSteps.get(slidingSteps.size() - 1).variables()).containsEntry("maxSum", 9);
        assertThatThrownBy(() -> sliding.generate(new AlgorithmModuleService.TraceRequest(List.of(1, 2), 0, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> sliding.generate(new AlgorithmModuleService.TraceRequest(List.of(1, 2), 3, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        PrefixSumTraceGenerator prefixSum = new PrefixSumTraceGenerator();
        List<AlgorithmModuleService.TraceStep> prefixSteps = prefixSum.generate(null);
        assertThat(prefixSteps.get(prefixSteps.size() - 1).variables())
                .containsEntry("prefix", List.of(0, 3, 4, 8, 9, 14, 23));
    }

    @Test
    void fibonacciDpComputesSequenceAndValidatesRange() {
        FibonacciDpTraceGenerator fib = new FibonacciDpTraceGenerator();
        List<AlgorithmModuleService.TraceStep> steps =
                fib.generate(new AlgorithmModuleService.TraceRequest(null, 8, null));
        AlgorithmModuleService.TraceStep last = steps.get(steps.size() - 1);
        assertThat(last.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        @SuppressWarnings("unchecked")
        List<Integer> dpSnapshot = (List<Integer>) last.stateSnapshot().get("array");
        assertThat(dpSnapshot).hasSize(9);
        assertThat(dpSnapshot.get(8)).isEqualTo(21);
        assertThat(last.variables()).containsEntry("ans", 21);

        List<AlgorithmModuleService.TraceStep> baseSteps =
                fib.generate(new AlgorithmModuleService.TraceRequest(null, 1, null));
        assertThat(baseSteps.get(baseSteps.size() - 1).variables()).containsEntry("ans", 1);

        for (int invalid : List.of(0, 25)) {
            assertThatThrownBy(() -> fib.generate(new AlgorithmModuleService.TraceRequest(null, invalid, null)))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                        assertThat(apiEx.getCode()).isEqualTo("INVALID_INPUT");
                    });
        }
    }

    @Test
    void coinChangeDpFindsMinCoinsAndHandlesZeroAndUnreachableAmounts() {
        CoinChangeDpTraceGenerator coinChange = new CoinChangeDpTraceGenerator();
        List<AlgorithmModuleService.TraceStep> steps =
                coinChange.generate(new AlgorithmModuleService.TraceRequest(List.of(1, 2, 5), 11, null));
        AlgorithmModuleService.TraceStep last = steps.get(steps.size() - 1);
        assertThat(last.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        assertThat(last.variables()).containsEntry("ans", 3);

        List<AlgorithmModuleService.TraceStep> unreachable =
                coinChange.generate(new AlgorithmModuleService.TraceRequest(List.of(2), 3, null));
        AlgorithmModuleService.TraceStep unreachableLast = unreachable.get(unreachable.size() - 1);
        assertThat(unreachableLast.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        assertThat(unreachableLast.variables()).containsEntry("ans", -1);

        List<AlgorithmModuleService.TraceStep> zeroAmount =
                coinChange.generate(new AlgorithmModuleService.TraceRequest(List.of(1, 2, 5), 0, null));
        AlgorithmModuleService.TraceStep zeroLast = zeroAmount.get(zeroAmount.size() - 1);
        assertThat(zeroLast.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        assertThat(zeroLast.variables()).containsEntry("ans", 0);

        assertThatThrownBy(() ->
                        coinChange.generate(new AlgorithmModuleService.TraceRequest(List.of(0, 2), 4, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        for (int invalidAmount : List.of(-1, 31)) {
            assertThatThrownBy(() -> coinChange.generate(
                            new AlgorithmModuleService.TraceRequest(List.of(1, 2), invalidAmount, null)))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        }
    }

    @Test
    void sieveOfEratosthenesFindsPrimesUpToNAndValidatesRange() {
        SieveOfEratosthenesTraceGenerator sieve = new SieveOfEratosthenesTraceGenerator();
        List<AlgorithmModuleService.TraceStep> steps =
                sieve.generate(new AlgorithmModuleService.TraceRequest(null, 20, null));
        AlgorithmModuleService.TraceStep last = steps.get(steps.size() - 1);
        assertThat(last.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        assertThat(last.variables()).containsEntry("primes", List.of(2, 3, 5, 7, 11, 13, 17, 19));
        assertThat(last.stateSnapshot().get("sortedIndices")).isEqualTo(List.of(2, 3, 5, 7, 11, 13, 17, 19));

        List<AlgorithmModuleService.TraceStep> minSteps =
                sieve.generate(new AlgorithmModuleService.TraceRequest(null, 2, null));
        assertThat(minSteps.get(minSteps.size() - 1).variables()).containsEntry("primes", List.of(2));

        for (int invalid : List.of(1, 31)) {
            assertThatThrownBy(() -> sieve.generate(new AlgorithmModuleService.TraceRequest(null, invalid, null)))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                        assertThat(apiEx.getCode()).isEqualTo("INVALID_INPUT");
                    });
        }
    }

    @Test
    void stringPatternGeneratorsHandleDefaultMultiMatchNoMatchLongPatternAndValidation() {
        List<TraceGenerator> stringGenerators = List.of(
                new KmpTraceGenerator(), new RabinKarpTraceGenerator(), new ZAlgorithmTraceGenerator());

        for (TraceGenerator gen : stringGenerators) {
            int maxLine = gen.referenceJavaCode().split("\n", -1).length;

            // Default input: "ababcabcabababd" contains "ababd" at index 10
            List<AlgorithmModuleService.TraceStep> defaultSteps = gen.generate(null);
            assertValidStringTrace(gen, defaultSteps, maxLine, List.of(10), true);

            // Overlapping multi-match: "ababa" contains "aba" at [0, 2]
            AlgorithmModuleService.TraceRequest multiMatchReq =
                    new AlgorithmModuleService.TraceRequest(null, null, null, "ababa", "aba", null);
            List<AlgorithmModuleService.TraceStep> multiSteps = gen.generate(multiMatchReq);
            assertValidStringTrace(gen, multiSteps, maxLine, List.of(0, 2), true);

            // No-match: emits NOT_FOUND and empty matchedIndices
            AlgorithmModuleService.TraceRequest noMatchReq =
                    new AlgorithmModuleService.TraceRequest(null, null, null, "abcdefgh", "xyz", null);
            List<AlgorithmModuleService.TraceStep> noMatchSteps = gen.generate(noMatchReq);
            assertValidStringTrace(gen, noMatchSteps, maxLine, List.of(), false);

            // Pattern longer than text: emits NOT_FOUND and ends cleanly with DONE
            AlgorithmModuleService.TraceRequest longPatternReq =
                    new AlgorithmModuleService.TraceRequest(null, null, null, "ab", "abcdef", null);
            List<AlgorithmModuleService.TraceStep> longPatternSteps = gen.generate(longPatternReq);
            assertValidStringTrace(gen, longPatternSteps, maxLine, List.of(), false);

            // Validation errors on blank or oversized text/pattern
            for (AlgorithmModuleService.TraceRequest invalidReq : List.of(
                    new AlgorithmModuleService.TraceRequest(null, null, null, "   ", "abc", null),
                    new AlgorithmModuleService.TraceRequest(null, null, null, "", "abc", null),
                    new AlgorithmModuleService.TraceRequest(null, null, null, "abc", "   ", null),
                    new AlgorithmModuleService.TraceRequest(null, null, null, "abc", "", null),
                    new AlgorithmModuleService.TraceRequest(null, null, null, "a".repeat(65), "a", null),
                    new AlgorithmModuleService.TraceRequest(null, null, null, "abc", "a".repeat(33), null))) {
                assertThatThrownBy(() -> gen.generate(invalidReq))
                        .isInstanceOf(ApiException.class)
                        .satisfies(ex -> {
                            ApiException apiEx = (ApiException) ex;
                            assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                            assertThat(apiEx.getCode()).isEqualTo("INVALID_INPUT");
                        });
            }
        }

        // Algorithm-specific auxiliary fields and variables
        List<AlgorithmModuleService.TraceStep> kmpSteps = new KmpTraceGenerator().generate(null);
        assertThat(kmpSteps.get(kmpSteps.size() - 1).stateSnapshot())
                .containsEntry("auxLabel", "LPS")
                .containsEntry("auxArray", List.of(0, 0, 1, 2, 0));

        List<AlgorithmModuleService.TraceStep> rkSteps = new RabinKarpTraceGenerator().generate(null);
        assertThat(rkSteps)
                .anySatisfy(step -> assertThat(step.variables()).containsKeys("hashPattern", "hashWindow"));

        List<AlgorithmModuleService.TraceStep> zSteps = new ZAlgorithmTraceGenerator().generate(null);
        assertThat(zSteps.get(zSteps.size() - 1).stateSnapshot()).containsEntry("auxLabel", "Z-Array");
        assertThat(zSteps.get(zSteps.size() - 1).stateSnapshot().get("auxArray")).isInstanceOf(List.class);
        assertThat(zSteps).anySatisfy(step -> assertThat(step.variables()).containsKeys("L", "R"));
    }

    @Test
    void rabinKarpWorstCaseMaxLengthStaysBelowStepLimitAndHandlesSpuriousHashCollision() {
        RabinKarpTraceGenerator rabinKarp = new RabinKarpTraceGenerator();
        int maxLine = rabinKarp.referenceJavaCode().split("\n", -1).length;

        // Worst-case max-length input: 64 'a's with 32 'a's matches at all 33 offsets [0..32]
        List<Integer> expectedWorstCaseMatches = java.util.stream.IntStream.rangeClosed(0, 32).boxed().toList();
        List<AlgorithmModuleService.TraceStep> worstCaseSteps = rabinKarp.generate(
                new AlgorithmModuleService.TraceRequest(null, null, null, "a".repeat(64), "a".repeat(32), null));
        assertThat(worstCaseSteps.size()).isLessThan(TraceBuilder.MAX_STEPS);
        assertValidStringTrace(rabinKarp, worstCaseSteps, maxLine, expectedWorstCaseMatches, true);

        // Spurious hash hit: "waaaaq" and "adwzla" share polynomial hash 128386125 mod 1_000_000_007 (base 256)
        List<AlgorithmModuleService.TraceStep> collisionOnlySteps = rabinKarp.generate(
                new AlgorithmModuleService.TraceRequest(null, null, null, "waaaaq", "adwzla", null));
        assertValidStringTrace(rabinKarp, collisionOnlySteps, maxLine, List.of(), false);
        assertThat(collisionOnlySteps).anySatisfy(step -> assertThat(step.variables())
                .containsEntry("hashPattern", 128386125L)
                .containsEntry("hashWindow", 128386125L)
                .containsEntry("exactMatch", false));

        List<AlgorithmModuleService.TraceStep> spuriousThenMatchSteps = rabinKarp.generate(
                new AlgorithmModuleService.TraceRequest(null, null, null, "waaaaqadwzla", "adwzla", null));
        assertValidStringTrace(rabinKarp, spuriousThenMatchSteps, maxLine, List.of(6), true);
        assertThat(spuriousThenMatchSteps).anySatisfy(step -> assertThat(step.variables())
                .containsEntry("i", 0)
                .containsEntry("hashPattern", 128386125L)
                .containsEntry("hashWindow", 128386125L)
                .containsEntry("exactMatch", false));
    }

    @Test
    void zAlgorithmHandlesDollarDelimiterCharactersInTextAndPattern() {
        ZAlgorithmTraceGenerator zAlgo = new ZAlgorithmTraceGenerator();
        int maxLine = zAlgo.referenceJavaCode().split("\n", -1).length;

        List<AlgorithmModuleService.TraceStep> textHasDollar = zAlgo.generate(
                new AlgorithmModuleService.TraceRequest(null, null, null, "a$a", "a", null));
        assertValidStringTrace(zAlgo, textHasDollar, maxLine, List.of(0, 2), true);

        List<AlgorithmModuleService.TraceStep> bothHaveDollar = zAlgo.generate(
                new AlgorithmModuleService.TraceRequest(null, null, null, "a$a$a", "a$a", null));
        assertValidStringTrace(zAlgo, bothHaveDollar, maxLine, List.of(0, 2), true);
    }

    @SuppressWarnings("unchecked")
    private void assertValidStringTrace(
            TraceGenerator gen,
            List<AlgorithmModuleService.TraceStep> steps,
            int maxLine,
            List<Integer> expectedMatches,
            boolean expectFound) {
        assertThat(steps).as("Steps for %s", gen.slug()).isNotEmpty();
        assertThat(steps.size()).isLessThanOrEqualTo(TraceBuilder.MAX_STEPS);

        for (AlgorithmModuleService.TraceStep step : steps) {
            assertThat(step.activeLine()).isBetween(1, maxLine);
            Map<String, Object> snap = step.stateSnapshot();
            assertThat(snap)
                    .containsKeys("text", "pattern", "textIndex", "patternIndex", "patternOffset", "matchedIndices");
            assertThatThrownBy(() -> snap.put("mutated", true))
                    .isInstanceOf(UnsupportedOperationException.class);
            List<Integer> matched = (List<Integer>) snap.get("matchedIndices");
            assertThatThrownBy(() -> matched.add(999)).isInstanceOf(UnsupportedOperationException.class);
            if (snap.containsKey("auxArray")) {
                List<Integer> aux = (List<Integer>) snap.get("auxArray");
                assertThatThrownBy(() -> aux.add(999)).isInstanceOf(UnsupportedOperationException.class);
            }
        }

        if (expectFound) {
            assertThat(steps)
                    .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.FOUND);
        } else {
            assertThat(steps)
                    .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.NOT_FOUND);
        }

        AlgorithmModuleService.TraceStep last = steps.get(steps.size() - 1);
        assertThat(last.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        assertThat(last.stateSnapshot().get("textIndex")).isEqualTo(-1);
        assertThat(last.stateSnapshot().get("patternIndex")).isEqualTo(-1);
        assertThat(last.stateSnapshot().get("matchedIndices")).isEqualTo(expectedMatches);
        assertThat(last.variables()).containsEntry("matchCount", expectedMatches.size());
    }

    @Test
    void twoDimensionalDpGeneratorsProduceImmutableGridsHandleEdgeCasesAndRespectMaxBounds() {
        assertThat(allGenerators).hasSize(39);

        // 0/1 Knapsack: default + capacity=0 + max bound (8 x 15) + validation
        ZeroOneKnapsackTraceGenerator knapsack = new ZeroOneKnapsackTraceGenerator();
        List<AlgorithmModuleService.TraceStep> ksDefault = knapsack.generate(null);
        assertValidDpGridTrace(knapsack, ksDefault, 5, 8);
        AlgorithmModuleService.TraceStep ksLast = ksDefault.get(ksDefault.size() - 1);
        assertThat(ksLast.variables()).containsEntry("maxProfit", 9);
        assertThat(ksLast.variables()).containsEntry("selectedItems", List.of(2, 3));

        List<AlgorithmModuleService.TraceStep> ksZeroCap = knapsack.generate(
                new AlgorithmModuleService.TraceRequest(List.of(2, 3), 0, null, null, null, List.of(5, 6)));
        assertValidDpGridTrace(knapsack, ksZeroCap, 3, 1);
        assertThat(ksZeroCap.get(ksZeroCap.size() - 1).variables())
                .containsEntry("maxProfit", 0)
                .containsEntry("selectedItems", List.of());

        List<AlgorithmModuleService.TraceStep> ksMax = knapsack.generate(new AlgorithmModuleService.TraceRequest(
                List.of(1, 2, 3, 4, 5, 6, 7, 8), 15, null, null, null, List.of(2, 4, 6, 8, 10, 12, 14, 16)));
        assertValidDpGridTrace(knapsack, ksMax, 9, 16);

        for (AlgorithmModuleService.TraceRequest invalidReq : List.of(
                new AlgorithmModuleService.TraceRequest(List.of(), 7, null, null, null, null),
                new AlgorithmModuleService.TraceRequest(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9), 7, null, null, null, null),
                new AlgorithmModuleService.TraceRequest(List.of(0, 2), 7, null, null, null, List.of(1, 2)),
                new AlgorithmModuleService.TraceRequest(List.of(1, 51), 7, null, null, null, List.of(1, 2)),
                new AlgorithmModuleService.TraceRequest(List.of(1, 2), 7, null, null, null, List.of(1, 2, 3)),
                new AlgorithmModuleService.TraceRequest(List.of(1, 2), -1, null, null, null, List.of(1, 2)),
                new AlgorithmModuleService.TraceRequest(List.of(1, 2), 16, null, null, null, List.of(1, 2)))) {
            assertInvalidInput(knapsack, invalidReq);
        }

        // Longest Common Subsequence: default + max bound (12 x 12) + validation
        LongestCommonSubsequenceTraceGenerator lcs = new LongestCommonSubsequenceTraceGenerator();
        List<AlgorithmModuleService.TraceStep> lcsDefault = lcs.generate(null);
        assertValidDpGridTrace(lcs, lcsDefault, 8, 7);
        assertThat(lcsDefault.get(lcsDefault.size() - 1).variables()).containsEntry("lcsLength", 4);

        List<AlgorithmModuleService.TraceStep> lcsMax = lcs.generate(
                new AlgorithmModuleService.TraceRequest(null, null, null, "ABCDEFGHIJKL", "ACEGIKBDFHJL", null));
        assertValidDpGridTrace(lcs, lcsMax, 13, 13);

        for (AlgorithmModuleService.TraceRequest invalidReq : List.of(
                new AlgorithmModuleService.TraceRequest(null, null, null, "   ", "ABC", null),
                new AlgorithmModuleService.TraceRequest(null, null, null, "A".repeat(13), "ABC", null),
                new AlgorithmModuleService.TraceRequest(null, null, null, "ABC", "B".repeat(13), null))) {
            assertInvalidInput(lcs, invalidReq);
        }

        // Edit Distance: default + identical + max bound (12 x 12) + validation
        EditDistanceTraceGenerator edit = new EditDistanceTraceGenerator();
        List<AlgorithmModuleService.TraceStep> editDefault = edit.generate(null);
        assertValidDpGridTrace(edit, editDefault, 6, 4);
        assertThat(editDefault.get(editDefault.size() - 1).variables()).containsEntry("editDistance", 3);

        List<AlgorithmModuleService.TraceStep> editSame = edit.generate(
                new AlgorithmModuleService.TraceRequest(null, null, null, "ALGO", "ALGO", null));
        assertValidDpGridTrace(edit, editSame, 5, 5);
        assertThat(editSame.get(editSame.size() - 1).variables()).containsEntry("editDistance", 0);

        List<AlgorithmModuleService.TraceStep> editMax = edit.generate(
                new AlgorithmModuleService.TraceRequest(null, null, null, "ABCDEFGHIJKL", "ZYXWVUTSRQPO", null));
        assertValidDpGridTrace(edit, editMax, 13, 13);
        assertThat(editMax.get(editMax.size() - 1).variables()).containsEntry("editDistance", 12);

        for (AlgorithmModuleService.TraceRequest invalidReq : List.of(
                new AlgorithmModuleService.TraceRequest(null, null, null, "", "ROS", null),
                new AlgorithmModuleService.TraceRequest(null, null, null, "A".repeat(13), "ROS", null),
                new AlgorithmModuleService.TraceRequest(null, null, null, "HORSE", "R".repeat(13), null))) {
            assertInvalidInput(edit, invalidReq);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void backtrackingGeneratorsProduceImmutableSnapshotsAndRespectBounds() {
        // N-Queens: n=1, n=2/3 NOT_FOUND, n=4 default, n=6 max bound, invalid bounds
        NQueensTraceGenerator nQueens = new NQueensTraceGenerator();
        int nQueensMaxLine = nQueens.referenceJavaCode().split("\n", -1).length;

        List<AlgorithmModuleService.TraceStep> nq4 = nQueens.generate(null);
        assertValidNQueensTrace(nq4, nQueensMaxLine, 4, 2);

        List<AlgorithmModuleService.TraceStep> nq1 =
                nQueens.generate(new AlgorithmModuleService.TraceRequest(null, 1, null));
        assertValidNQueensTrace(nq1, nQueensMaxLine, 1, 1);

        for (int unsolvable : List.of(2, 3)) {
            List<AlgorithmModuleService.TraceStep> steps =
                    nQueens.generate(new AlgorithmModuleService.TraceRequest(null, unsolvable, null));
            assertValidNQueensTrace(steps, nQueensMaxLine, unsolvable, 0);
            assertThat(steps)
                    .anyMatch(s -> s.operationType() == AlgorithmModuleService.TraceOperationType.NOT_FOUND);
        }

        List<AlgorithmModuleService.TraceStep> nq6 =
                nQueens.generate(new AlgorithmModuleService.TraceRequest(null, 6, null));
        assertValidNQueensTrace(nq6, nQueensMaxLine, 6, 4);

        for (int invalidN : List.of(0, 7)) {
            assertInvalidInput(nQueens, new AlgorithmModuleService.TraceRequest(null, invalidN, null));
        }

        // Subsets / Power Set: default (3 -> 8), max bound (4 -> 16), validation
        SubsetsTraceGenerator subsets = new SubsetsTraceGenerator();
        int subsetsMaxLine = subsets.referenceJavaCode().split("\n", -1).length;
        List<AlgorithmModuleService.TraceStep> subsetsDefault = subsets.generate(null);
        assertValidBacktrackingListTrace(subsetsDefault, subsetsMaxLine, 8, false);

        List<AlgorithmModuleService.TraceStep> subsetsMax = subsets.generate(
                new AlgorithmModuleService.TraceRequest(List.of(1, 2, 3, 4), null, null));
        assertValidBacktrackingListTrace(subsetsMax, subsetsMaxLine, 16, false);

        for (List<Integer> invalidArr : List.<List<Integer>>of(List.of(), List.of(1, 2, 3, 4, 5))) {
            assertThatThrownBy(() ->
                            subsets.generate(new AlgorithmModuleService.TraceRequest(invalidArr, null, null)))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        }

        // Permutations: default (3 -> 6), max bound (4 -> 24, <= 250 steps), validation
        PermutationsTraceGenerator perms = new PermutationsTraceGenerator();
        int permsMaxLine = perms.referenceJavaCode().split("\n", -1).length;
        List<AlgorithmModuleService.TraceStep> permsDefault = perms.generate(null);
        assertValidBacktrackingListTrace(permsDefault, permsMaxLine, 6, true);

        List<AlgorithmModuleService.TraceStep> permsMax = perms.generate(
                new AlgorithmModuleService.TraceRequest(List.of(1, 2, 3, 4), null, null));
        assertThat(permsMax.size()).isLessThanOrEqualTo(250);
        assertValidBacktrackingListTrace(permsMax, permsMaxLine, 24, true);

        for (List<Integer> invalidArr : List.<List<Integer>>of(List.of(), List.of(1, 2, 3, 4, 5))) {
            assertThatThrownBy(() ->
                            perms.generate(new AlgorithmModuleService.TraceRequest(invalidArr, null, null)))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        }
    }

    private static void assertInvalidInput(TraceGenerator gen, AlgorithmModuleService.TraceRequest req) {
        assertThatThrownBy(() -> gen.generate(req))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(apiEx.getCode()).isEqualTo("INVALID_INPUT");
                });
    }

    @SuppressWarnings("unchecked")
    private static void assertValidDpGridTrace(
            TraceGenerator gen,
            List<AlgorithmModuleService.TraceStep> steps,
            int expectedRows,
            int expectedCols) {
        int maxLine = gen.referenceJavaCode().split("\n", -1).length;
        assertThat(steps).isNotEmpty();
        assertThat(steps.size()).isLessThanOrEqualTo(TraceBuilder.MAX_STEPS);

        for (AlgorithmModuleService.TraceStep step : steps) {
            assertThat(step.activeLine()).isBetween(1, maxLine);
            Map<String, Object> snap = step.stateSnapshot();
            assertThat(snap)
                    .containsKeys(
                            "grid",
                            "rowLabels",
                            "colLabels",
                            "activeCell",
                            "dependencyCells",
                            "highlightedCells",
                            "mode");
            assertThatThrownBy(() -> snap.put("mutated", true))
                    .isInstanceOf(UnsupportedOperationException.class);

            List<List<Integer>> grid = (List<List<Integer>>) snap.get("grid");
            assertThat(grid).hasSize(expectedRows);
            assertThat(grid.get(0)).hasSize(expectedCols);
            assertThatThrownBy(() -> grid.add(List.of())).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> grid.get(0).add(99)).isInstanceOf(UnsupportedOperationException.class);

            List<String> rowLabels = (List<String>) snap.get("rowLabels");
            List<String> colLabels = (List<String>) snap.get("colLabels");
            assertThat(rowLabels).hasSize(expectedRows);
            assertThat(colLabels).hasSize(expectedCols);
            assertThatThrownBy(() -> rowLabels.add("x")).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> colLabels.add("x")).isInstanceOf(UnsupportedOperationException.class);

            List<List<Integer>> deps = (List<List<Integer>>) snap.get("dependencyCells");
            List<List<Integer>> highlights = (List<List<Integer>>) snap.get("highlightedCells");
            assertThatThrownBy(() -> deps.add(List.of(0, 0))).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> highlights.add(List.of(0, 0))).isInstanceOf(UnsupportedOperationException.class);
        }

        AlgorithmModuleService.TraceStep last = steps.get(steps.size() - 1);
        assertThat(last.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        assertThat(last.stateSnapshot().get("mode")).isEqualTo("DONE");
        assertThat(last.stateSnapshot().get("activeCell")).isNull();
    }

    @SuppressWarnings("unchecked")
    private static void assertValidNQueensTrace(
            List<AlgorithmModuleService.TraceStep> steps,
            int maxLine,
            int expectedSize,
            int expectedSolutions) {
        assertThat(steps).isNotEmpty();
        assertThat(steps.size()).isLessThanOrEqualTo(TraceBuilder.MAX_STEPS);

        for (AlgorithmModuleService.TraceStep step : steps) {
            assertThat(step.activeLine()).isBetween(1, maxLine);
            Map<String, Object> snap = step.stateSnapshot();
            assertThat(snap).containsKeys("board", "row", "col", "conflicts", "solutionsCount");
            assertThatThrownBy(() -> snap.put("mutated", true))
                    .isInstanceOf(UnsupportedOperationException.class);

            List<List<Integer>> board = (List<List<Integer>>) snap.get("board");
            assertThat(board).hasSize(expectedSize);
            assertThat(board.get(0)).hasSize(expectedSize);
            assertThatThrownBy(() -> board.add(List.of())).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> board.get(0).add(1)).isInstanceOf(UnsupportedOperationException.class);

            List<List<Integer>> conflicts = (List<List<Integer>>) snap.get("conflicts");
            assertThatThrownBy(() -> conflicts.add(List.of(0, 0)))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        AlgorithmModuleService.TraceStep last = steps.get(steps.size() - 1);
        assertThat(last.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        assertThat(last.stateSnapshot().get("solutionsCount")).isEqualTo(expectedSolutions);
        assertThat(last.variables()).containsEntry("solutionsCount", expectedSolutions);
    }

    @SuppressWarnings("unchecked")
    private static void assertValidBacktrackingListTrace(
            List<AlgorithmModuleService.TraceStep> steps,
            int maxLine,
            int expectedSolutions,
            boolean expectUsed) {
        assertThat(steps).isNotEmpty();
        assertThat(steps.size()).isLessThanOrEqualTo(TraceBuilder.MAX_STEPS);

        for (AlgorithmModuleService.TraceStep step : steps) {
            assertThat(step.activeLine()).isBetween(1, maxLine);
            Map<String, Object> snap = step.stateSnapshot();
            assertThat(snap).containsKeys("candidates", "path", "solutions", "action");
            if (expectUsed) {
                assertThat(snap).containsKey("used");
                List<Boolean> used = (List<Boolean>) snap.get("used");
                assertThatThrownBy(() -> used.add(true)).isInstanceOf(UnsupportedOperationException.class);
            } else {
                assertThat(snap).containsKey("index");
            }
            assertThatThrownBy(() -> snap.put("mutated", true))
                    .isInstanceOf(UnsupportedOperationException.class);
            List<Integer> candidates = (List<Integer>) snap.get("candidates");
            List<Integer> path = (List<Integer>) snap.get("path");
            List<List<Integer>> solutions = (List<List<Integer>>) snap.get("solutions");
            assertThatThrownBy(() -> candidates.add(99)).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> path.add(99)).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> solutions.add(List.of())).isInstanceOf(UnsupportedOperationException.class);
        }

        AlgorithmModuleService.TraceStep last = steps.get(steps.size() - 1);
        assertThat(last.operationType()).isEqualTo(AlgorithmModuleService.TraceOperationType.DONE);
        assertThat(last.stateSnapshot().get("action")).isEqualTo("DONE");
        List<List<Integer>> finalSolutions =
                (List<List<Integer>>) last.stateSnapshot().get("solutions");
        assertThat(finalSolutions).hasSize(expectedSolutions);
    }
}
