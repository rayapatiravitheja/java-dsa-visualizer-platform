package com.algoviz.qa;

import static org.assertj.core.api.Assertions.assertThat;

import com.algoviz.algorithm.domain.AlgorithmCategory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.yaml.snakeyaml.Yaml;

class OpenApiContractParityTest {

    private record Endpoint(String method, String path) {}

    @Test
    @SuppressWarnings("unchecked")
    void everyOpenApiV1EndpointHasMatchingSpringControllerMapping() throws Exception {
        Path specPath = Files.exists(Path.of("docs/API_SPECIFICATION.yaml"))
                ? Path.of("docs/API_SPECIFICATION.yaml")
                : Path.of("../docs/API_SPECIFICATION.yaml");
        assertThat(Files.exists(specPath)).as("OpenAPI spec file exists").isTrue();

        Map<String, Object> doc = new Yaml().load(Files.readString(specPath));
        Map<String, Object> paths = (Map<String, Object>) doc.get("paths");
        assertThat(paths).isNotEmpty();

        Set<Endpoint> specEndpoints = new HashSet<>();
        for (Map.Entry<String, Object> entry : paths.entrySet()) {
            String rawPath = normalizePath(entry.getKey());
            if (!rawPath.startsWith("/api/v1/")) {
                continue;
            }
            Map<String, Object> methods = (Map<String, Object>) entry.getValue();
            for (String key : methods.keySet()) {
                String upper = key.toUpperCase();
                if (Set.of("GET", "POST", "PUT", "PATCH", "DELETE").contains(upper)) {
                    specEndpoints.add(new Endpoint(upper, rawPath));
                }
            }
        }

        Set<Endpoint> controllerEndpoints = discoverSpringControllerEndpoints();
        List<Endpoint> missing = new ArrayList<>();
        for (Endpoint required : specEndpoints) {
            boolean matched = controllerEndpoints.stream()
                    .anyMatch(c -> c.method().equals(required.method())
                            && pathsEquivalent(required.path(), c.path()));
            if (!matched) {
                missing.add(required);
            }
        }

        assertThat(missing)
                .as("OpenAPI endpoints missing from Spring controllers: %s", missing)
                .isEmpty();
        assertThat(specEndpoints.size()).isGreaterThanOrEqualTo(50);
    }

    @Test
    @SuppressWarnings("unchecked")
    void algorithmCategoryAndDtoSchemasMatchOpenApiSpec() throws Exception {
        Path specPath = Files.exists(Path.of("docs/API_SPECIFICATION.yaml"))
                ? Path.of("docs/API_SPECIFICATION.yaml")
                : Path.of("../docs/API_SPECIFICATION.yaml");
        Map<String, Object> doc = new Yaml().load(Files.readString(specPath));
        Map<String, Object> components = (Map<String, Object>) doc.get("components");
        Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");

        Map<String, Object> categorySchema = (Map<String, Object>) schemas.get("AlgorithmCategory");
        List<String> specCategories = (List<String>) categorySchema.get("enum");
        List<String> javaCategories =
                Arrays.stream(AlgorithmCategory.values()).map(Enum::name).toList();
        assertThat(specCategories).containsExactlyInAnyOrderElementsOf(javaCategories);
        assertThat(specCategories).hasSize(16);

        Map<String, Object> summaryProps =
                (Map<String, Object>) ((Map<String, Object>) schemas.get("AlgorithmSummary")).get("properties");
        assertThat(summaryProps).containsKeys("subCategory", "traceSupported", "stable", "displayOrder");

        Map<String, Object> detailProps =
                (Map<String, Object>) ((Map<String, Object>) schemas.get("AlgorithmDetailResponse")).get("properties");
        assertThat(detailProps).containsKeys("subCategory", "traceSupported", "stable", "javaNote", "displayOrder");

        Map<String, Object> traceRequestProps =
                (Map<String, Object>) ((Map<String, Object>) schemas.get("TraceRequest")).get("properties");
        assertThat(traceRequestProps)
                .containsKeys("arrayInput", "targetValue", "graphInput", "textInput", "patternInput", "valuesInput");
    }

    private Set<Endpoint> discoverSpringControllerEndpoints() throws ClassNotFoundException {
        Set<Endpoint> endpoints = new HashSet<>();
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        for (BeanDefinition bd : scanner.findCandidateComponents("com.algoviz")) {
            Class<?> clazz = Class.forName(bd.getBeanClassName());
            String[] classPrefixes = extractClassPrefixes(clazz);
            for (var method : clazz.getDeclaredMethods()) {
                addMethodEndpoints(endpoints, classPrefixes, method);
            }
        }
        return endpoints;
    }

    private String[] extractClassPrefixes(Class<?> clazz) {
        RequestMapping rm = clazz.getAnnotation(RequestMapping.class);
        if (rm == null) {
            return new String[] {""};
        }
        String[] paths = rm.value().length > 0 ? rm.value() : rm.path();
        return paths.length > 0 ? paths : new String[] {""};
    }

    private void addMethodEndpoints(
            Set<Endpoint> out, String[] classPrefixes, java.lang.reflect.Method method) {
        GetMapping get = method.getAnnotation(GetMapping.class);
        if (get != null) {
            add(out, "GET", classPrefixes, pick(get.value(), get.path()));
        }
        PostMapping post = method.getAnnotation(PostMapping.class);
        if (post != null) {
            add(out, "POST", classPrefixes, pick(post.value(), post.path()));
        }
        PutMapping put = method.getAnnotation(PutMapping.class);
        if (put != null) {
            add(out, "PUT", classPrefixes, pick(put.value(), put.path()));
        }
        PatchMapping patch = method.getAnnotation(PatchMapping.class);
        if (patch != null) {
            add(out, "PATCH", classPrefixes, pick(patch.value(), patch.path()));
        }
        DeleteMapping del = method.getAnnotation(DeleteMapping.class);
        if (del != null) {
            add(out, "DELETE", classPrefixes, pick(del.value(), del.path()));
        }
        RequestMapping req = method.getAnnotation(RequestMapping.class);
        if (req != null) {
            String[] mPaths = pick(req.value(), req.path());
            RequestMethod[] reqMethods = req.method().length > 0
                    ? req.method()
                    : new RequestMethod[] {RequestMethod.GET};
            for (RequestMethod rm : reqMethods) {
                add(out, rm.name(), classPrefixes, mPaths);
            }
        }
    }

    private String[] pick(String[] value, String[] path) {
        if (value != null && value.length > 0) {
            return value;
        }
        if (path != null && path.length > 0) {
            return path;
        }
        return new String[] {""};
    }

    private void add(Set<Endpoint> out, String httpMethod, String[] prefixes, String[] methodPaths) {
        for (String prefix : prefixes) {
            for (String mPath : methodPaths) {
                out.add(new Endpoint(httpMethod, normalizePath(prefix + "/" + mPath)));
            }
        }
    }

    private String normalizePath(String raw) {
        String collapsed = ("/" + raw).replaceAll("/+", "/");
        if (collapsed.length() > 1 && collapsed.endsWith("/")) {
            collapsed = collapsed.substring(0, collapsed.length() - 1);
        }
        return collapsed;
    }

    private boolean pathsEquivalent(String specPath, String controllerPath) {
        String normalizedSpec = specPath.replaceAll("\\{[^}]+}", "{param}");
        String normalizedController = controllerPath.replaceAll("\\{[^}]+}", "{param}");
        return normalizedSpec.equals(normalizedController);
    }
}
