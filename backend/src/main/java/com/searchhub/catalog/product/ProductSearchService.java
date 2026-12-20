package com.searchhub.catalog.product;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

@Service
public class ProductSearchService {

    /** Deterministic order: name, then id as a tie-breaker so pages never overlap or skip rows. */
    private static final Sort ORDER = Sort.by(Sort.Order.asc("nameKey"), Sort.Order.asc("id"));

    /** Highest code point; "prefix" + this is an exclusive upper bound for "starts with prefix". */
    private static final String UPPER_SENTINEL = new String(Character.toChars(Character.MAX_CODE_POINT));

    private final MongoTemplate mongoTemplate;

    public ProductSearchService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public SearchResponse search(SearchCriteria criteria) {
        long total = mongoTemplate.count(buildFilterQuery(criteria), Product.class);
        long offset = (long) criteria.page() * criteria.size();

        // Skip the paged query entirely when the page is past the end.
        List<ProductDto> items = offset >= total
                ? List.of()
                : mongoTemplate.find(buildPageQuery(criteria), Product.class).stream()
                        .map(ProductDto::from)
                        .toList();

        return SearchResponse.of(items, criteria.page(), criteria.size(), total);
    }

    /**
     * Filter only (used for both the count and the page). The prefix match is a plain range query
     * on nameKey, so user input is never interpreted as a regex and the index can be used.
     */
    Query buildFilterQuery(SearchCriteria criteria) {
        Criteria filter = Criteria.where("active").is(true);
        if (criteria.category() != null) {
            filter = filter.and("category").is(criteria.category().name());
        }
        if (!criteria.prefix().isEmpty()) {
            filter = filter.and("nameKey").gte(criteria.prefix()).lt(criteria.prefix() + UPPER_SENTINEL);
        }
        return new Query(filter);
    }

    /** Filter + sort + skip/limit, all executed by MongoDB. */
    Query buildPageQuery(SearchCriteria criteria) {
        return buildFilterQuery(criteria)
                .with(ORDER)
                .skip((long) criteria.page() * criteria.size())
                .limit(criteria.size());
    }
}
