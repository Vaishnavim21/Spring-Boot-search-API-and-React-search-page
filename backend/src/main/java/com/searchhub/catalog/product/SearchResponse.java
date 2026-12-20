package com.searchhub.catalog.product;

import java.util.List;

public record SearchResponse(List<ProductDto> items, int page, int size, long total, int totalPages) {

    public static SearchResponse of(List<ProductDto> items, int page, int size, long total) {
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        return new SearchResponse(items, page, size, total, totalPages);
    }
}
