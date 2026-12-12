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
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;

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
}
