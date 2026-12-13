package com.algoviz.algorithm.service;

import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.PriorityTier;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class AlgorithmCatalogLoader {

    private static final String CATALOG_PATH = "curriculum/algorithms/catalog.json";

    public record CatalogEntry(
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
            Boolean stable,
            String javaNote,
            int displayOrder) {

        public CatalogEntry {
            defaultInput = defaultInput == null
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(defaultInput));
            maxInputSize = maxInputSize > 0 ? maxInputSize : 30;
        }
    }

    private final List<CatalogEntry> entries;

    @Autowired
    public AlgorithmCatalogLoader(ObjectMapper objectMapper) {
        this.entries = readFromClasspath(objectMapper);
    }

    private AlgorithmCatalogLoader(List<CatalogEntry> entries) {
        this.entries = List.copyOf(entries);
    }

    public static AlgorithmCatalogLoader empty() {
        return new AlgorithmCatalogLoader(List.of());
    }

    public List<CatalogEntry> loadCatalog() {
        return entries;
    }

    private static List<CatalogEntry> readFromClasspath(ObjectMapper objectMapper) {
        ClassPathResource resource = new ClassPathResource(CATALOG_PATH);
        try (InputStream in = resource.getInputStream()) {
            List<CatalogEntry> loaded = objectMapper.readValue(in, new TypeReference<>() {});
            return List.copyOf(loaded);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load algorithm catalog from " + CATALOG_PATH, ex);
        }
    }
}
