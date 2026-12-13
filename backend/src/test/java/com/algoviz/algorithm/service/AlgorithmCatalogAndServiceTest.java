package com.algoviz.algorithm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.AlgorithmEntity;
import com.algoviz.algorithm.repository.AlgorithmRepository;
import com.algoviz.algorithm.trace.AvlTreeTraceGenerator;
import com.algoviz.algorithm.trace.BfsTraceGenerator;
import com.algoviz.algorithm.trace.BinarySearchTraceGenerator;
import com.algoviz.algorithm.trace.BstTraceGenerator;
import com.algoviz.algorithm.trace.BubbleSortTraceGenerator;
import com.algoviz.algorithm.trace.DfsTraceGenerator;
import com.algoviz.algorithm.trace.DijkstraTraceGenerator;
import com.algoviz.algorithm.trace.DsLabEngine;
import com.algoviz.algorithm.trace.HeapTraceGenerator;
import com.algoviz.algorithm.trace.InsertionSortTraceGenerator;
import com.algoviz.algorithm.trace.LinearSearchTraceGenerator;
import com.algoviz.algorithm.trace.LinkedListDsTraceGenerator;
import com.algoviz.algorithm.trace.MergeSortTraceGenerator;
import com.algoviz.algorithm.trace.QueueDsTraceGenerator;
import com.algoviz.algorithm.trace.QuickSortTraceGenerator;
import com.algoviz.algorithm.trace.SelectionSortTraceGenerator;
import com.algoviz.algorithm.trace.StackDsTraceGenerator;
import com.algoviz.algorithm.trace.TraceGenerator;
import com.algoviz.core.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;

class AlgorithmCatalogAndServiceTest {

    private AlgorithmRepository repository;
    private AlgorithmCatalogLoader catalogLoader;
    private AlgorithmServiceImpl service;
    private List<TraceGenerator> generators;

    @BeforeEach
    void setUp() {
        repository = mock(AlgorithmRepository.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ObjectMapper objectMapper = new ObjectMapper();
        catalogLoader = new AlgorithmCatalogLoader(objectMapper);
        generators = List.of(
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
        service = new AlgorithmServiceImpl(
                repository, generators, new DsLabEngine(), objectMapper, redisTemplate, catalogLoader);
    }

    @Test
    void catalogCoversAll14CategoriesWithExactSpecSection8CountsAndDistinctSlugs() {
        List<AlgorithmCatalogLoader.CatalogEntry> entries = catalogLoader.loadCatalog();
        assertThat(entries).hasSize(209);

        Set<String> slugs = entries.stream()
                .map(AlgorithmCatalogLoader.CatalogEntry::slug)
                .collect(Collectors.toSet());
        assertThat(slugs).hasSize(209);

        Map<AlgorithmCategory, Long> countsByCategory = new EnumMap<>(AlgorithmCategory.class);
        for (AlgorithmCatalogLoader.CatalogEntry entry : entries) {
            countsByCategory.merge(entry.category(), 1L, Long::sum);
        }

        assertThat(countsByCategory).containsEntry(AlgorithmCategory.ARRAYS_TECHNIQUES, 13L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.SORTING, 11L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.STRINGS, 11L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.LINKED_LIST, 12L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.STACK_QUEUE, 14L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.TREE, 28L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.GRAPH, 30L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.DYNAMIC_PROGRAMMING, 28L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.GREEDY, 12L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.BACKTRACKING, 12L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.BIT_MANIPULATION, 12L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.MATHEMATICAL, 15L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.COMPUTATIONAL_GEOMETRY, 6L);
        assertThat(countsByCategory).containsEntry(AlgorithmCategory.CONCURRENCY_ADVANCED, 5L);
        assertThat(countsByCategory).doesNotContainKey(AlgorithmCategory.SEARCHING);
        assertThat(countsByCategory).doesNotContainKey(AlgorithmCategory.LINEAR_DS);
    }

    @Test
    void everyCatalogEntryHasCompleteMetadataAndCleanJava21ReferenceCode() {
        List<AlgorithmCatalogLoader.CatalogEntry> entries = catalogLoader.loadCatalog();

        assertThat(entries).allSatisfy(entry -> {
            assertThat(entry.slug()).isNotBlank();
            assertThat(entry.slug().length()).isLessThanOrEqualTo(100);
            assertThat(entry.name()).isNotBlank();
            assertThat(entry.name().length()).isLessThanOrEqualTo(150);
            assertThat(entry.category()).isNotNull();
            assertThat(entry.priorityTier()).isNotNull();
            assertThat(entry.description()).isNotBlank();
            assertThat(entry.timeComplexity()).isNotBlank();
            assertThat(entry.timeComplexity().length()).isLessThanOrEqualTo(100);
            assertThat(entry.spaceComplexity()).isNotBlank();
            assertThat(entry.spaceComplexity().length()).isLessThanOrEqualTo(100);
            assertThat(entry.referenceJavaCode()).isNotBlank();
            assertThat(entry.referenceJavaCode()).doesNotContain("TODO").doesNotContain("FIXME");
            assertThat(entry.maxInputSize()).isBetween(1, 100);
            assertThat(entry.displayOrder()).isPositive();
            if (entry.subCategory() != null) {
                assertThat(entry.subCategory().length()).isLessThanOrEqualTo(100);
            }
            if (entry.category() == AlgorithmCategory.SORTING) {
                assertThat(entry.stable()).isNotNull();
            }
        });

        Map<String, AlgorithmCatalogLoader.CatalogEntry> bySlug = entries.stream()
                .collect(Collectors.toMap(AlgorithmCatalogLoader.CatalogEntry::slug, e -> e));

        Map<String, List<String>> expectedHelpersBySlug = Map.of(
                "linked-list-merge-sort", List.of("mergeTwoLists("),
                "johnsons-algorithm", List.of("bellmanFord(", "dijkstra("),
                "boruvkas-mst", List.of("int find("),
                "min-cut", List.of("bfsPath("),
                "partition-equal-subset-sum", List.of("hasSubsetSum("),
                "segmented-sieve", List.of("sievePrimes("),
                "modular-inverse", List.of("extendedGcd("),
                "chinese-remainder-theorem", List.of("modInverse(", "extendedGcd("),
                "fermats-little-theorem", List.of("modPow("),
                "ncr-mod-p", List.of("modPow("));

        expectedHelpersBySlug.forEach((slug, helpers) -> {
            String code = bySlug.get(slug).referenceJavaCode();
            for (String helper : helpers) {
                assertThat(code).as("%s declares helper %s", slug, helper).contains(helper);
            }
        });
    }

    @Test
    void getAlgorithmReturnsReferenceOnlyEntriesAndJavaNotes() {
        AlgorithmModuleService.AlgorithmDetailResponse ahoCorasick = service.getAlgorithm("aho-corasick");
        assertThat(ahoCorasick.slug()).isEqualTo("aho-corasick");
        assertThat(ahoCorasick.category()).isEqualTo(AlgorithmCategory.STRINGS);
        assertThat(ahoCorasick.traceSupported()).isFalse();
        assertThat(ahoCorasick.referenceJavaCode()).isNotBlank();

        AlgorithmModuleService.AlgorithmDetailResponse timSort = service.getAlgorithm("tim-sort");
        assertThat(timSort.category()).isEqualTo(AlgorithmCategory.SORTING);
        assertThat(timSort.stable()).isTrue();
        assertThat(timSort.traceSupported()).isFalse();
        assertThat(timSort.javaNote()).contains("Dual-Pivot QuickSort");

        AlgorithmModuleService.AlgorithmDetailResponse bubbleSort = service.getAlgorithm("bubble-sort");
        assertThat(bubbleSort.traceSupported()).isTrue();
        assertThat(bubbleSort.referenceJavaCode()).isEqualTo(new BubbleSortTraceGenerator().referenceJavaCode());
    }

    @Test
    void generateTraceRejectsReferenceOnlyEntriesWith422AndMissingWith404() {
        assertThatThrownBy(() -> service.generateTrace(
                        "tim-sort", new AlgorithmModuleService.TraceRequest(null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                    assertThat(apiEx.getCode()).isEqualTo("TRACE_NOT_SUPPORTED");
                });

        assertThatThrownBy(() -> service.generateTrace(
                        "non-existent-algorithm", new AlgorithmModuleService.TraceRequest(null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(apiEx.getCode()).isEqualTo("ALGORITHM_NOT_FOUND");
                });
    }

    @Test
    void legacyQueriesAndFullListingReturnMergedOrderedCatalogAndUpsertSeedsAll209Entries() {
        List<AlgorithmModuleService.AlgorithmSummary> searching =
                service.listAlgorithms(AlgorithmCategory.SEARCHING, null, null);
        assertThat(searching).hasSize(13);
        assertThat(searching)
                .extracting(AlgorithmModuleService.AlgorithmSummary::slug)
                .startsWith("linear-search", "binary-search");

        List<AlgorithmModuleService.AlgorithmSummary> linearDs =
                service.listAlgorithms(AlgorithmCategory.LINEAR_DS, null, null);
        assertThat(linearDs).hasSize(26);
        assertThat(linearDs)
                .extracting(AlgorithmModuleService.AlgorithmSummary::slug)
                .contains("stack", "queue", "linked-list", "lru-cache", "monotonic-stack");

        List<AlgorithmModuleService.AlgorithmSummary> all = service.listAlgorithms(null, null, null);
        assertThat(all).hasSize(209);
        assertThat(all.get(0).category()).isEqualTo(AlgorithmCategory.ARRAYS_TECHNIQUES);
        assertThat(all.get(0).slug()).isEqualTo("linear-search");
        assertThat(all.get(all.size() - 1).category()).isEqualTo(AlgorithmCategory.CONCURRENCY_ADVANCED);

        when(repository.findBySlug(any())).thenReturn(Optional.empty());
        service.upsertSeedAlgorithms();

        ArgumentCaptor<AlgorithmEntity> captor = ArgumentCaptor.forClass(AlgorithmEntity.class);
        verify(repository, times(209)).save(captor.capture());

        long traceEnabledCount = captor.getAllValues().stream()
                .filter(AlgorithmEntity::isTraceSupported)
                .count();
        assertThat(traceEnabledCount).isEqualTo(generators.size());
    }
}
