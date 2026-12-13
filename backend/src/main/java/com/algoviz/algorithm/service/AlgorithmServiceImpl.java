package com.algoviz.algorithm.service;

import com.algoviz.algorithm.api.AlgorithmModuleService;
import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.AlgorithmEntity;
import com.algoviz.algorithm.domain.PriorityTier;
import com.algoviz.algorithm.repository.AlgorithmRepository;
import com.algoviz.algorithm.trace.DsLabEngine;
import com.algoviz.algorithm.trace.TraceGenerator;
import com.algoviz.core.exception.ApiException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Collections;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AlgorithmServiceImpl implements AlgorithmModuleService {

    private static final Duration TRACE_CACHE_TTL = Duration.ofHours(2);

    private static final Comparator<AlgorithmSummary> SUMMARY_COMPARATOR = Comparator.comparingInt(
                    (AlgorithmSummary s) -> categoryOrder(s.category()))
            .thenComparingInt(AlgorithmSummary::displayOrder)
            .thenComparing(AlgorithmSummary::name);

    private final AlgorithmRepository algorithmRepository;
    private final Map<String, TraceGenerator> generatorsBySlug;
    private final Map<String, AlgorithmCatalogLoader.CatalogEntry> catalogBySlug;
    private final Map<String, ResolvedAlgorithm> resolvedBySlug;
    private final DsLabEngine dsLabEngine;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    public AlgorithmServiceImpl(
            AlgorithmRepository algorithmRepository,
            List<TraceGenerator> generators,
            DsLabEngine dsLabEngine,
            ObjectMapper objectMapper,
            StringRedisTemplate redisTemplate) {
        this(
                algorithmRepository,
                generators,
                dsLabEngine,
                objectMapper,
                redisTemplate,
                AlgorithmCatalogLoader.empty());
    }

    @Autowired
    public AlgorithmServiceImpl(
            AlgorithmRepository algorithmRepository,
            List<TraceGenerator> generators,
            DsLabEngine dsLabEngine,
            ObjectMapper objectMapper,
            StringRedisTemplate redisTemplate,
            AlgorithmCatalogLoader catalogLoader) {
        this.algorithmRepository = algorithmRepository;
        this.generatorsBySlug =
                generators.stream().collect(Collectors.toMap(TraceGenerator::slug, Function.identity()));
        Map<String, AlgorithmCatalogLoader.CatalogEntry> catalogMap = new LinkedHashMap<>();
        if (catalogLoader != null) {
            for (AlgorithmCatalogLoader.CatalogEntry entry : catalogLoader.loadCatalog()) {
                catalogMap.put(entry.slug(), entry);
            }
        }
        this.catalogBySlug = Collections.unmodifiableMap(catalogMap);
        this.resolvedBySlug = buildResolvedMap(this.catalogBySlug, this.generatorsBySlug);
        this.dsLabEngine = dsLabEngine;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<AlgorithmSummary> listAlgorithms(
            AlgorithmCategory category, Boolean isDsLab, PriorityTier priorityTier) {
        Set<AlgorithmCategory> allowedCategories = expandCategories(category);
        List<AlgorithmEntity> persisted = allowedCategories.isEmpty()
                ? algorithmRepository.findPublishedFiltered(null, isDsLab, priorityTier)
                : algorithmRepository.findPublishedFilteredInCategories(allowedCategories, isDsLab, priorityTier);
        if (!persisted.isEmpty()) {
            return persisted.stream()
                    .map(a -> new AlgorithmSummary(
                            a.getSlug(),
                            a.getName(),
                            a.getCategory(),
                            a.getSubCategory(),
                            a.getPriorityTier(),
                            a.getTimeComplexity(),
                            a.getSpaceComplexity(),
                            a.isDsLab(),
                            a.isTraceSupported(),
                            a.getStable(),
                            a.getDisplayOrder()))
                    .sorted(SUMMARY_COMPARATOR)
                    .toList();
        }
        return resolvedBySlug.values().stream()
                .filter(a -> allowedCategories.isEmpty() || allowedCategories.contains(a.category()))
                .filter(a -> isDsLab == null || a.isDsLab() == isDsLab)
                .filter(a -> priorityTier == null || a.priorityTier() == priorityTier)
                .map(ResolvedAlgorithm::toSummary)
                .sorted(SUMMARY_COMPARATOR)
                .toList();
    }

    @Override
    public AlgorithmDetailResponse getAlgorithm(String slug) {
        ResolvedAlgorithm resolved = resolvedBySlug.get(slug);
        if (resolved == null) {
            throw ApiException.notFound("ALGORITHM_NOT_FOUND", "Algorithm not found: " + slug);
        }
        return resolved.toDetail();
    }

    @Override
    public TraceResponse generateTrace(String slug, TraceRequest request) {
        TraceGenerator gen = generatorsBySlug.get(slug);
        if (gen == null) {
            if (catalogBySlug.containsKey(slug)) {
                throw ApiException.unprocessable(
                        "TRACE_NOT_SUPPORTED",
                        "Interactive step trace is not yet available for "
                                + slug
                                + "; use Java Sandbox or Reference view.");
            }
            throw ApiException.notFound("ALGORITHM_NOT_FOUND", "Algorithm not found: " + slug);
        }
        String cacheKey = buildTraceCacheKey(slug, request);
        TraceResponse cached = tryReadCache(cacheKey);
        if (cached != null) {
            return cached;
        }
        List<TraceStep> steps = gen.generate(request);
        TraceResponse response = new TraceResponse(gen.slug(), gen.referenceJavaCode(), steps.size(), steps);
        tryWriteCache(cacheKey, response);
        return response;
    }

    @Override
    public TraceResponse executeDsOperation(String structure, DsLabOperationRequest request) {
        return dsLabEngine.execute(structure, request);
    }

    @Override
    @Transactional
    public void upsertSeedAlgorithms() {
        for (ResolvedAlgorithm alg : resolvedBySlug.values()) {
            AlgorithmEntity entity =
                    algorithmRepository.findBySlug(alg.slug()).orElseGet(AlgorithmEntity::new);
            entity.setSlug(alg.slug());
            entity.setName(alg.name());
            entity.setCategory(alg.category());
            entity.setSubCategory(alg.subCategory());
            entity.setPriorityTier(alg.priorityTier());
            entity.setDescription(alg.description());
            entity.setTimeComplexity(alg.timeComplexity());
            entity.setSpaceComplexity(alg.spaceComplexity());
            entity.setReferenceJavaCode(alg.referenceJavaCode());
            entity.setDefaultInputJson(writeJson(alg.defaultInput()));
            entity.setMaxInputSize(alg.maxInputSize());
            entity.setDsLab(alg.isDsLab());
            entity.setTraceSupported(alg.traceSupported());
            entity.setStable(alg.stable());
            entity.setJavaNote(alg.javaNote());
            entity.setDisplayOrder(alg.displayOrder());
            entity.setPublished(true);
            algorithmRepository.save(entity);
        }
    }

    private static Map<String, ResolvedAlgorithm> buildResolvedMap(
            Map<String, AlgorithmCatalogLoader.CatalogEntry> catalogBySlug,
            Map<String, TraceGenerator> generatorsBySlug) {
        Map<String, ResolvedAlgorithm> merged = new LinkedHashMap<>();
        for (AlgorithmCatalogLoader.CatalogEntry entry : catalogBySlug.values()) {
            TraceGenerator gen = generatorsBySlug.get(entry.slug());
            if (gen != null) {
                merged.put(entry.slug(), fromGeneratorAndCatalog(gen, entry));
            } else {
                merged.put(entry.slug(), fromCatalog(entry));
            }
        }
        for (TraceGenerator gen : generatorsBySlug.values()) {
            if (!merged.containsKey(gen.slug())) {
                merged.put(gen.slug(), fromGeneratorAndCatalog(gen, null));
            }
        }
        return Collections.unmodifiableMap(merged);
    }

    private static ResolvedAlgorithm fromGeneratorAndCatalog(
            TraceGenerator gen, AlgorithmCatalogLoader.CatalogEntry entry) {
        String subCategory = gen.subCategory() != null
                ? gen.subCategory()
                : (entry != null ? entry.subCategory() : null);
        Boolean stable = gen.stable() != null ? gen.stable() : (entry != null ? entry.stable() : null);
        String javaNote = gen.javaNote() != null ? gen.javaNote() : (entry != null ? entry.javaNote() : null);
        int displayOrder = gen.displayOrder() > 0
                ? gen.displayOrder()
                : (entry != null ? entry.displayOrder() : 0);
        return new ResolvedAlgorithm(
                gen.slug(),
                gen.name(),
                gen.category(),
                subCategory,
                gen.priorityTier(),
                gen.description(),
                gen.timeComplexity(),
                gen.spaceComplexity(),
                gen.referenceJavaCode(),
                gen.defaultInput(),
                gen.maxInputSize(),
                gen.isDsLab(),
                true,
                stable,
                javaNote,
                displayOrder);
    }

    private static ResolvedAlgorithm fromCatalog(AlgorithmCatalogLoader.CatalogEntry entry) {
        return new ResolvedAlgorithm(
                entry.slug(),
                entry.name(),
                entry.category(),
                entry.subCategory(),
                entry.priorityTier(),
                entry.description(),
                entry.timeComplexity(),
                entry.spaceComplexity(),
                entry.referenceJavaCode(),
                entry.defaultInput(),
                entry.maxInputSize(),
                entry.isDsLab(),
                false,
                entry.stable(),
                entry.javaNote(),
                entry.displayOrder());
    }

    private static int categoryOrder(AlgorithmCategory category) {
        if (category == null) {
            return Integer.MAX_VALUE;
        }
        return switch (category) {
            case ARRAYS_TECHNIQUES -> 1;
            case SORTING -> 2;
            case STRINGS -> 3;
            case LINKED_LIST -> 4;
            case STACK_QUEUE -> 5;
            case TREE -> 6;
            case GRAPH -> 7;
            case DYNAMIC_PROGRAMMING -> 8;
            case GREEDY -> 9;
            case BACKTRACKING -> 10;
            case BIT_MANIPULATION -> 11;
            case MATHEMATICAL -> 12;
            case COMPUTATIONAL_GEOMETRY -> 13;
            case CONCURRENCY_ADVANCED -> 14;
            case SEARCHING -> 15;
            case LINEAR_DS -> 16;
        };
    }

    private Set<AlgorithmCategory> expandCategories(AlgorithmCategory category) {
        if (category == null) {
            return Set.of();
        }
        return switch (category) {
            case SEARCHING -> Set.of(AlgorithmCategory.SEARCHING, AlgorithmCategory.ARRAYS_TECHNIQUES);
            case LINEAR_DS -> Set.of(
                    AlgorithmCategory.LINEAR_DS, AlgorithmCategory.LINKED_LIST, AlgorithmCategory.STACK_QUEUE);
            default -> Set.of(category);
        };
    }

    private String writeJson(Map<String, Object> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (Exception ex) {
            return "{}";
        }
    }

    String buildTraceCacheKey(String slug, TraceRequest request) {
        try {
            TraceRequest effective = request != null ? request : new TraceRequest(null, null, null);
            Map<String, Object> canonical = new LinkedHashMap<>();
            canonical.put("arrayInput", effective.arrayInput());
            canonical.put("targetValue", effective.targetValue());
            canonical.put("graphInput", canonicalizeValue(effective.graphInput()));
            canonical.put("textInput", effective.textInput());
            canonical.put("patternInput", effective.patternInput());
            canonical.put("valuesInput", effective.valuesInput());
            String payload = objectMapper.writeValueAsString(canonical);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(payload.getBytes(StandardCharsets.UTF_8));
            return "viz:trace:" + slug + ":" + HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            return "viz:trace:" + slug + ":default";
        }
    }

    private Object canonicalizeValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> sorted = new LinkedHashMap<>();
            map.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.nullsFirst(Comparator.comparing(String::valueOf))))
                    .forEach(entry -> sorted.put(
                            entry.getKey() == null ? "null" : String.valueOf(entry.getKey()),
                            canonicalizeValue(entry.getValue())));
            return sorted;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(this::canonicalizeValue).toList();
        }
        return value;
    }

    private TraceResponse tryReadCache(String key) {
        try {
            var ops = redisTemplate != null ? redisTemplate.opsForValue() : null;
            if (ops == null) {
                return null;
            }
            String raw = ops.get(key);
            if (raw != null && !raw.isBlank()) {
                return objectMapper.readValue(raw, new TypeReference<>() {});
            }
        } catch (Exception ignored) {
            // Redis unavailability should not break deterministic trace generation
        }
        return null;
    }

    private void tryWriteCache(String key, TraceResponse response) {
        try {
            var ops = redisTemplate != null ? redisTemplate.opsForValue() : null;
            if (ops == null) {
                return;
            }
            ops.set(key, objectMapper.writeValueAsString(response), TRACE_CACHE_TTL);
        } catch (Exception ignored) {
            // Redis cache write failure is non-fatal
        }
    }

    private record ResolvedAlgorithm(
            String slug,
            String name,
            AlgorithmCategory category,
            String subCategory,
            PriorityTier priorityTier,
            String description,
            String timeComplexity,
            String spaceComplexity,
            String referenceJavaCode,
            Map<String, Object> defaultInput,
            int maxInputSize,
            boolean isDsLab,
            boolean traceSupported,
            Boolean stable,
            String javaNote,
            int displayOrder) {

        AlgorithmSummary toSummary() {
            return new AlgorithmSummary(
                    slug,
                    name,
                    category,
                    subCategory,
                    priorityTier,
                    timeComplexity,
                    spaceComplexity,
                    isDsLab,
                    traceSupported,
                    stable,
                    displayOrder);
        }

        AlgorithmDetailResponse toDetail() {
            return new AlgorithmDetailResponse(
                    slug,
                    name,
                    category,
                    subCategory,
                    priorityTier,
                    description,
                    timeComplexity,
                    spaceComplexity,
                    referenceJavaCode,
                    defaultInput,
                    maxInputSize,
                    isDsLab,
                    traceSupported,
                    stable,
                    javaNote,
                    displayOrder);
        }
    }
}
