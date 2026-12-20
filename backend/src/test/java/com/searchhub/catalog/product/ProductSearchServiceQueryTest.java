package com.searchhub.catalog.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.query.Query;

/** Checks the query that would be sent to MongoDB, without needing a database. */
class ProductSearchServiceQueryTest {

    private final ProductSearchService service = new ProductSearchService(null);

    @Test
    void alwaysFiltersOnActive() {
        Query query = service.buildFilterQuery(SearchCriteria.of(null, null, null, null));

        assertEquals(true, query.getQueryObject().get("active"));
        assertFalse(query.getQueryObject().containsKey("nameKey"));
        assertFalse(query.getQueryObject().containsKey("category"));
    }

    @Test
    void prefixBecomesARangeNotARegex() {
        Query query = service.buildFilterQuery(SearchCriteria.of("A+B", null, null, null));

        Document nameKey = (Document) query.getQueryObject().get("nameKey");
        assertEquals("a+b", nameKey.get("$gte"));
        assertTrue(nameKey.getString("$lt").startsWith("a+b"));
        assertFalse(query.getQueryObject().toJson().contains("$regex"));
    }

    @Test
    void regexMetacharactersStayLiteral() {
        Query query = service.buildFilterQuery(SearchCriteria.of(".*", null, null, null));

        Document nameKey = (Document) query.getQueryObject().get("nameKey");
        assertEquals(".*", nameKey.get("$gte"));
        assertFalse(query.getQueryObject().toJson().contains("$regex"));
    }

    @Test
    void combinesCategoryWithPrefix() {
        Query query = service.buildFilterQuery(SearchCriteria.of("alpha", "TOOLS", null, null));

        assertEquals("TOOLS", query.getQueryObject().get("category"));
        assertEquals(true, query.getQueryObject().get("active"));
        assertTrue(query.getQueryObject().containsKey("nameKey"));
    }

    @Test
    void pageQuerySortsAndPaginatesInTheDatabase() {
        Query query = service.buildPageQuery(SearchCriteria.of("alpha", null, "2", "10"));

        assertEquals(20, query.getSkip());
        assertEquals(10, query.getLimit());
        Document sort = query.getSortObject();
        assertEquals(1, sort.get("nameKey"));
        assertEquals(1, sort.get("id"));
        assertEquals("nameKey", sort.keySet().iterator().next());
    }
}
