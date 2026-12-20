package com.searchhub.catalog.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.searchhub.catalog.seed.DataSeeder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs the real search against a real MongoDB (Testcontainers). Skipped automatically when Docker
 * is not available.
 */
@DataMongoTest
@Testcontainers(disabledWithoutDocker = true)
@Import(ProductSearchService.class)
class ProductSearchIntegrationTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired
    ProductSearchService service;

    @Autowired
    MongoTemplate mongoTemplate;

    @BeforeEach
    void loadFixtures() {
        mongoTemplate.remove(new Query(), Product.class);
        mongoTemplate.insert(DataSeeder.fixtures(), Product.class);
    }

    private SearchResponse search(String q, String category, String page, String size) {
        return service.search(SearchCriteria.of(q, category, page, size));
    }

    private static List<String> ids(SearchResponse response) {
        return response.items().stream().map(ProductDto::id).toList();
    }

    @Test
    void prefixSearchIsCaseAndWhitespaceInsensitiveAndExcludesHiddenProducts() {
        SearchResponse response = search(" ALPHA ", "TOOLS", null, null);

        assertEquals(List.of("FIX-001", "FIX-002", "FIX-003"), ids(response));
        assertEquals(3, response.total());
    }

    @Test
    void plusSignIsLiteral() {
        assertEquals(List.of("FIX-005"), ids(search("A+B", null, null, null)));
    }

    @Test
    void regexSyntaxMatchesNothing() {
        SearchResponse response = search(".*", null, null, null);

        assertTrue(response.items().isEmpty());
        assertEquals(0, response.total());
        assertEquals(0, response.totalPages());
    }

    @Test
    void categoryAndPrefixAreCombinedWithAnd() {
        assertEquals(List.of("FIX-007"), ids(search("alpha", "OFFICE", null, null)));
    }

    @Test
    void blankQueryReturnsAllActiveProductsSortedByNameThenId() {
        SearchResponse response = search("", null, null, null);

        assertEquals(List.of("FIX-005", "FIX-006", "FIX-001", "FIX-002", "FIX-003", "FIX-007"), ids(response));
        assertEquals(6, response.total());
    }

    @Test
    void paginatesInOrderAndKeepsTotalForOutOfRangePages() {
        SearchResponse first = search("alpha", "TOOLS", "0", "2");
        SearchResponse second = search("alpha", "TOOLS", "1", "2");
        SearchResponse beyond = search("alpha", "TOOLS", "2", "2");

        assertEquals(List.of("FIX-001", "FIX-002"), ids(first));
        assertEquals(3, first.total());
        assertEquals(2, first.totalPages());

        assertEquals(List.of("FIX-003"), ids(second));

        assertTrue(beyond.items().isEmpty());
        assertEquals(3, beyond.total());
        assertEquals(2, beyond.totalPages());
    }

    @Test
    void noMatchesGivesZeroTotalAndZeroPages() {
        SearchResponse response = search("zzz", null, null, null);

        assertTrue(response.items().isEmpty());
        assertEquals(0, response.total());
        assertEquals(0, response.totalPages());
    }
}
