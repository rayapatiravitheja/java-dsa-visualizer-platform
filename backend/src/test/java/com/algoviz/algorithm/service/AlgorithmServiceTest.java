package com.algoviz.algorithm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class AlgorithmServiceTest {

    private AlgorithmRepository repository;
    private AlgorithmServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(AlgorithmRepository.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        List<TraceGenerator> generators = List.of(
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
                repository, generators, new DsLabEngine(), new ObjectMapper(), redisTemplate);
    }

    @Test
    void legacySearchingAndLinearDsQueriesExpandToCanonicalCategories() {
        List<AlgorithmModuleService.AlgorithmSummary> searching =
                service.listAlgorithms(AlgorithmCategory.SEARCHING, null, null);
        assertThat(searching)
                .extracting(AlgorithmModuleService.AlgorithmSummary::slug)
                .containsExactly("linear-search", "binary-search");
        assertThat(searching)
                .extracting(AlgorithmModuleService.AlgorithmSummary::category)
                .containsOnly(AlgorithmCategory.ARRAYS_TECHNIQUES);

        List<AlgorithmModuleService.AlgorithmSummary> linearDs =
                service.listAlgorithms(AlgorithmCategory.LINEAR_DS, null, null);
        assertThat(linearDs)
                .extracting(AlgorithmModuleService.AlgorithmSummary::slug)
                .containsExactlyInAnyOrder("stack", "queue", "linked-list");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<AlgorithmCategory>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(repository, org.mockito.Mockito.times(2))
                .findPublishedFilteredInCategories(captor.capture(), isNull(), isNull());
        assertThat(captor.getAllValues().get(0))
                .containsExactlyInAnyOrder(AlgorithmCategory.SEARCHING, AlgorithmCategory.ARRAYS_TECHNIQUES);
        assertThat(captor.getAllValues().get(1))
                .containsExactlyInAnyOrder(
                        AlgorithmCategory.LINEAR_DS,
                        AlgorithmCategory.LINKED_LIST,
                        AlgorithmCategory.STACK_QUEUE);
    }

    @Test
    void persistedEntitiesExposeExpandedMetadataAndSortingStability() {
        AlgorithmEntity bubble = new AlgorithmEntity();
        bubble.setSlug("bubble-sort");
        bubble.setName("Bubble Sort");
        bubble.setCategory(AlgorithmCategory.SORTING);
        bubble.setPriorityTier(com.algoviz.algorithm.domain.PriorityTier.P0);
        bubble.setTimeComplexity("O(n^2)");
        bubble.setSpaceComplexity("O(1)");
        bubble.setDsLab(false);
        bubble.setTraceSupported(true);
        bubble.setStable(true);
        bubble.setDisplayOrder(1);

        when(repository.findPublishedFilteredInCategories(
                        eq(Set.of(AlgorithmCategory.SORTING)), isNull(), isNull()))
                .thenReturn(List.of(bubble));

        List<AlgorithmModuleService.AlgorithmSummary> sorting =
                service.listAlgorithms(AlgorithmCategory.SORTING, null, null);
        assertThat(sorting).hasSize(1);
        assertThat(sorting.get(0).traceSupported()).isTrue();
        assertThat(sorting.get(0).stable()).isTrue();
        assertThat(sorting.get(0).displayOrder()).isEqualTo(1);

        AlgorithmModuleService.AlgorithmDetailResponse detail = service.getAlgorithm("bubble-sort");
        assertThat(detail.category()).isEqualTo(AlgorithmCategory.SORTING);
        assertThat(detail.traceSupported()).isTrue();
        assertThat(detail.stable()).isTrue();
        assertThat(detail.displayOrder()).isEqualTo(1);
    }

    @Test
    void upsertSeedAlgorithmsPersistsCategoryAndMetadataFields() {
        when(repository.findBySlug(any())).thenReturn(Optional.empty());
        service.upsertSeedAlgorithms();

        ArgumentCaptor<AlgorithmEntity> entityCaptor = ArgumentCaptor.forClass(AlgorithmEntity.class);
        verify(repository, org.mockito.Mockito.times(16)).save(entityCaptor.capture());

        AlgorithmEntity binarySearch = entityCaptor.getAllValues().stream()
                .filter(e -> e.getSlug().equals("binary-search"))
                .findFirst()
                .orElseThrow();
        assertThat(binarySearch.getCategory()).isEqualTo(AlgorithmCategory.ARRAYS_TECHNIQUES);
        assertThat(binarySearch.isTraceSupported()).isTrue();
        assertThat(binarySearch.getDisplayOrder()).isEqualTo(2);

        AlgorithmEntity bst = entityCaptor.getAllValues().stream()
                .filter(e -> e.getSlug().equals("bst"))
                .findFirst()
                .orElseThrow();
        assertThat(bst.getSubCategory()).isEqualTo("6.2 Binary Search Tree (BST)");
        assertThat(bst.getDisplayOrder()).isEqualTo(14);
    }

    @Test
    void traceRequestThreeArgConstructorAndJacksonCompatibilityWork() throws Exception {
        AlgorithmModuleService.TraceRequest legacy =
                new AlgorithmModuleService.TraceRequest(List.of(4, 2, 7), 7, Map.of("directed", false));
        assertThat(legacy.arrayInput()).containsExactly(4, 2, 7);
        assertThat(legacy.targetValue()).isEqualTo(7);
        assertThat(legacy.graphInput()).containsEntry("directed", false);
        assertThat(legacy.textInput()).isNull();
        assertThat(legacy.patternInput()).isNull();
        assertThat(legacy.valuesInput()).isNull();

        ObjectMapper mapper = new ObjectMapper();
        AlgorithmModuleService.TraceRequest fromLegacyJson = mapper.readValue(
                "{\"arrayInput\":[1,3,5],\"targetValue\":3,\"graphInput\":null}",
                AlgorithmModuleService.TraceRequest.class);
        assertThat(fromLegacyJson.arrayInput()).containsExactly(1, 3, 5);
        assertThat(fromLegacyJson.textInput()).isNull();
        assertThat(fromLegacyJson.patternInput()).isNull();
        assertThat(fromLegacyJson.valuesInput()).isNull();

        AlgorithmModuleService.TraceRequest fromExtendedJson = mapper.readValue(
                """
                {
                  "arrayInput": [1, 3, 4],
                  "targetValue": 7,
                  "graphInput": null,
                  "textInput": "ababc",
                  "patternInput": "abc",
                  "valuesInput": [10, 20, 30]
                }
                """,
                AlgorithmModuleService.TraceRequest.class);
        assertThat(fromExtendedJson.textInput()).isEqualTo("ababc");
        assertThat(fromExtendedJson.patternInput()).isEqualTo("abc");
        assertThat(fromExtendedJson.valuesInput()).containsExactly(10, 20, 30);
    }

    @Test
    void buildTraceCacheKeyDistinguishesTextPatternValuesAndCanonicalizesGraph() {
        AlgorithmModuleService.TraceRequest base = new AlgorithmModuleService.TraceRequest(
                List.of(1, 2, 3), 5, null, "ababc", "aba", List.of(10, 20, 30));
        AlgorithmModuleService.TraceRequest diffText = new AlgorithmModuleService.TraceRequest(
                List.of(1, 2, 3), 5, null, "ababd", "aba", List.of(10, 20, 30));
        AlgorithmModuleService.TraceRequest diffPattern = new AlgorithmModuleService.TraceRequest(
                List.of(1, 2, 3), 5, null, "ababc", "abb", List.of(10, 20, 30));
        AlgorithmModuleService.TraceRequest diffValues = new AlgorithmModuleService.TraceRequest(
                List.of(1, 2, 3), 5, null, "ababc", "aba", List.of(10, 20, 31));
        AlgorithmModuleService.TraceRequest swappedTextPattern = new AlgorithmModuleService.TraceRequest(
                List.of(1, 2, 3), 5, null, "aba", "ababc", List.of(10, 20, 30));

        String baseKey = service.buildTraceCacheKey("kmp-pattern-matching", base);
        assertThat(baseKey).startsWith("viz:trace:kmp-pattern-matching:");
        assertThat(baseKey).isNotEqualTo(service.buildTraceCacheKey("kmp-pattern-matching", diffText));
        assertThat(baseKey).isNotEqualTo(service.buildTraceCacheKey("kmp-pattern-matching", diffPattern));
        assertThat(baseKey).isNotEqualTo(service.buildTraceCacheKey("kmp-pattern-matching", diffValues));
        assertThat(baseKey).isNotEqualTo(service.buildTraceCacheKey("kmp-pattern-matching", swappedTextPattern));

        Map<String, Object> graphA = new LinkedHashMap<>();
        graphA.put("b", 2);
        graphA.put("a", 1);
        Map<String, Object> graphB = new LinkedHashMap<>();
        graphB.put("a", 1);
        graphB.put("b", 2);

        String keyGraphA = service.buildTraceCacheKey(
                "bfs", new AlgorithmModuleService.TraceRequest(null, 0, graphA, "txt", "pat", List.of(1)));
        String keyGraphB = service.buildTraceCacheKey(
                "bfs", new AlgorithmModuleService.TraceRequest(null, 0, graphB, "txt", "pat", List.of(1)));
        assertThat(keyGraphA).isEqualTo(keyGraphB);

        assertThat(service.buildTraceCacheKey("bfs", null))
                .isEqualTo(service.buildTraceCacheKey(
                        "bfs", new AlgorithmModuleService.TraceRequest(null, null, null)))
                .doesNotEndWith(":default");

        Map<String, Object> nullKeyGraph = new HashMap<>();
        nullKeyGraph.put(null, 42);
        nullKeyGraph.put("start", 0);
        String keyNullGraph = service.buildTraceCacheKey(
                "bfs", new AlgorithmModuleService.TraceRequest(null, null, nullKeyGraph));
        assertThat(keyNullGraph).startsWith("viz:trace:bfs:").doesNotEndWith(":default");

        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        StringRedisTemplate spyRedis = mock(StringRedisTemplate.class);
        when(spyRedis.opsForValue()).thenReturn(valueOps);
        AlgorithmServiceImpl cachingService = new AlgorithmServiceImpl(
                repository,
                List.of(new LinearSearchTraceGenerator()),
                new DsLabEngine(),
                new ObjectMapper(),
                spyRedis);

        cachingService.generateTrace("linear-search", base);
        cachingService.generateTrace("linear-search", diffValues);

        ArgumentCaptor<String> cacheKeyCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOps, org.mockito.Mockito.times(2)).get(cacheKeyCaptor.capture());
        assertThat(cacheKeyCaptor.getAllValues().get(0)).isNotEqualTo(cacheKeyCaptor.getAllValues().get(1));
    }

    @Test
    void traceRequestValidationEnforcesBoundsOnNewFields() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            AlgorithmModuleService.TraceRequest valid = new AlgorithmModuleService.TraceRequest(
                    List.of(1, 2), 2, null, "a".repeat(64), "b".repeat(32), List.of(0, 9999));
            assertThat(validator.validate(valid)).isEmpty();

            AlgorithmModuleService.TraceRequest validNulls =
                    new AlgorithmModuleService.TraceRequest(List.of(1, 2), null, null);
            assertThat(validator.validate(validNulls)).isEmpty();

            AlgorithmModuleService.TraceRequest textTooLong = new AlgorithmModuleService.TraceRequest(
                    List.of(1), null, null, "a".repeat(65), null, null);
            assertThat(validator.validate(textTooLong)).isNotEmpty();

            AlgorithmModuleService.TraceRequest patternTooLong = new AlgorithmModuleService.TraceRequest(
                    List.of(1), null, null, null, "b".repeat(33), null);
            assertThat(validator.validate(patternTooLong)).isNotEmpty();

            AlgorithmModuleService.TraceRequest emptyValues = new AlgorithmModuleService.TraceRequest(
                    List.of(1), null, null, null, null, List.of());
            assertThat(validator.validate(emptyValues)).isNotEmpty();

            AlgorithmModuleService.TraceRequest tooManyValues = new AlgorithmModuleService.TraceRequest(
                    List.of(1), null, null, null, null, Collections.nCopies(31, 1));
            assertThat(validator.validate(tooManyValues)).isNotEmpty();

            AlgorithmModuleService.TraceRequest negativeValue = new AlgorithmModuleService.TraceRequest(
                    List.of(1), null, null, null, null, List.of(-1));
            assertThat(validator.validate(negativeValue)).isNotEmpty();

            AlgorithmModuleService.TraceRequest valueAboveMax = new AlgorithmModuleService.TraceRequest(
                    List.of(1), null, null, null, null, List.of(10000));
            assertThat(validator.validate(valueAboveMax)).isNotEmpty();

            AlgorithmModuleService.TraceRequest nullArrayElement = new AlgorithmModuleService.TraceRequest(
                    Arrays.asList(1, null), null, null);
            assertThat(validator.validate(nullArrayElement)).isNotEmpty();

            AlgorithmModuleService.TraceRequest nullValuesElement = new AlgorithmModuleService.TraceRequest(
                    List.of(1), null, null, null, null, Arrays.asList(10, null));
            assertThat(validator.validate(nullValuesElement)).isNotEmpty();
        }
    }
}
