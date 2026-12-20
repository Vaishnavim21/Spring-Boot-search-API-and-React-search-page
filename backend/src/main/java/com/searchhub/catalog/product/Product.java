package com.searchhub.catalog.product;

import java.util.Locale;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Stored product. {@code nameKey} is the lowercase form of {@code name} and is what prefix
 * search runs against.
 *
 * <p>Indexes match the two query shapes (every query filters on active and sorts by nameKey, _id):
 * <ul>
 *   <li>active, nameKey, _id: no category filter</li>
 *   <li>active, category, nameKey, _id: category filter (equality fields first, then the range/sort fields)</li>
 * </ul>
 */
@Document(collection = "products")
@CompoundIndexes({
        @CompoundIndex(name = "active_nameKey_id", def = "{'active': 1, 'nameKey': 1, '_id': 1}"),
        @CompoundIndex(name = "active_category_nameKey_id",
                def = "{'active': 1, 'category': 1, 'nameKey': 1, '_id': 1}")
})
public record Product(
        @Id String id,
        String name,
        String nameKey,
        Category category,
        int priceCents,
        boolean active) {

    public static Product of(String id, String name, Category category, int priceCents, boolean active) {
        return new Product(id, name, name.toLowerCase(Locale.ROOT), category, priceCents, active);
    }
}
