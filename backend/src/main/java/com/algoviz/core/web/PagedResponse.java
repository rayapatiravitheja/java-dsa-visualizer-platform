package com.algoviz.core.web;

import java.util.List;
import org.springframework.data.domain.Page;

public record PagedResponse<T>(
        int page, int size, long totalElements, int totalPages, boolean hasNext, List<T> items) {

    public static <T> PagedResponse<T> from(Page<T> springPage) {
        return new PagedResponse<>(
                springPage.getNumber(),
                springPage.getSize(),
                springPage.getTotalElements(),
                springPage.getTotalPages(),
                springPage.hasNext(),
                springPage.getContent());
    }
}
