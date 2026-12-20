package com.searchhub.catalog.product;

/** Public shape of a product in search results; internal fields (nameKey, active) are not exposed. */
public record ProductDto(String id, String name, Category category, int priceCents) {

    public static ProductDto from(Product product) {
        return new ProductDto(product.id(), product.name(), product.category(), product.priceCents());
    }
}
