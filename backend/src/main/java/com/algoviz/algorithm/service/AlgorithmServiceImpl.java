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
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AlgorithmServiceImpl implements AlgorithmModuleService {

    private static final Duration TRACE_CACHE_TTL = Duration.ofHours(2);

    private final AlgorithmRepository algorithmRepository;
    private final Map<String, TraceGenerator> generatorsBySlug;
    private final DsLabEngine dsLabEngine;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    public AlgorithmServiceImpl(
            AlgorithmRepository algorithmRepository,
            List<TraceGenerator> generators,
            DsLabEngine dsLabEngine,
            ObjectMapper objectMapper,
            StringRedisTemplate redisTemplate) {
        this.algorithmRepository = algorithmRepository;
        this.generatorsBySlug =
                generators.stream().collect(Collectors.toMap(TraceGenerator::slug, Function.identity()));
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
                    .toList();
        }
        return generatorsBySlug.values().stream()
                .filter(g -> allowedCategories.isEmpty() || allowedCategories.contains(g.category()))
                .filter(g -> isDsLab == null || g.isDsLab() == isDsLab)
                .filter(g -> priorityTier == null || g.priorityTier() == priorityTier)
                .sorted(Comparator.comparingInt(TraceGenerator::displayOrder).thenComparing(TraceGenerator::name))
                .map(g -> new AlgorithmSummary(
                        g.slug(),
                        g.name(),
                        g.category(),
                        g.subCategory(),
                        g.priorityTier(),
                        g.timeComplexity(),
                        g.spaceComplexity(),
                        g.isDsLab(),
                        true,
                        g.stable(),
                        g.displayOrder()))
                .toList();
    }

    @Override
    public AlgorithmDetailResponse getAlgorithm(String slug) {
        TraceGenerator gen = generatorsBySlug.get(slug);
        if (gen == null) {
            throw ApiException.notFound("ALGORITHM_NOT_FOUND", "Algorithm not found: " + slug);
        }
        return new AlgorithmDetailResponse(
                gen.slug(),
                gen.name(),
                gen.category(),
                gen.subCategory(),
                gen.priorityTier(),
                gen.description(),
                gen.timeComplexity(),
                gen.spaceComplexity(),
                gen.referenceJavaCode(),
                gen.defaultInput(),
                gen.maxInputSize(),
                gen.isDsLab(),
                true,
                gen.stable(),
                gen.javaNote(),
                gen.displayOrder());
    }

    @Override
    public TraceResponse generateTrace(String slug, TraceRequest request) {
        TraceGenerator gen = generatorsBySlug.get(slug);
        if (gen == null) {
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
        for (TraceGenerator gen : generatorsBySlug.values()) {
            AlgorithmEntity entity =
                    algorithmRepository.findBySlug(gen.slug()).orElseGet(AlgorithmEntity::new);
            entity.setSlug(gen.slug());
            entity.setName(gen.name());
            entity.setCategory(gen.category());
            entity.setSubCategory(gen.subCategory());
            entity.setPriorityTier(gen.priorityTier());
            entity.setDescription(gen.description());
            entity.setTimeComplexity(gen.timeComplexity());
            entity.setSpaceComplexity(gen.spaceComplexity());
            entity.setReferenceJavaCode(gen.referenceJavaCode());
            entity.setDefaultInputJson(writeJson(gen.defaultInput()));
            entity.setMaxInputSize(gen.maxInputSize());
            entity.setDsLab(gen.isDsLab());
            entity.setTraceSupported(true);
            entity.setStable(gen.stable());
            entity.setJavaNote(gen.javaNote());
            entity.setDisplayOrder(gen.displayOrder());
            entity.setPublished(true);
            algorithmRepository.save(entity);
        }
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

    private String buildTraceCacheKey(String slug, TraceRequest request) {
        try {
            String payload = objectMapper.writeValueAsString(request);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(payload.getBytes(StandardCharsets.UTF_8));
            return "viz:trace:" + slug + ":" + HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            return "viz:trace:" + slug + ":default";
        }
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
}
