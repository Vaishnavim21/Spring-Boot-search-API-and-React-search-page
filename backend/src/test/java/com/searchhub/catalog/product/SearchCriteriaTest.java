package com.searchhub.catalog.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SearchCriteriaTest {

    @Test
    void appliesDefaultsWhenNothingIsProvided() {
        SearchCriteria criteria = SearchCriteria.of(null, null, null, null);

        assertEquals("", criteria.prefix());
        assertNull(criteria.category());
        assertEquals(0, criteria.page());
        assertEquals(20, criteria.size());
    }

    @Test
    void trimsAndLowercasesQuery() {
        assertEquals("alpha", SearchCriteria.of("  ALPHA ", null, null, null).prefix());
    }

    @Test
    void keepsRegexCharactersLiteral() {
        assertEquals("a+b", SearchCriteria.of("A+B", null, null, null).prefix());
        assertEquals(".*", SearchCriteria.of(".*", null, null, null).prefix());
    }

    @Test
    void blankQueryMatchesEverything() {
        assertEquals("", SearchCriteria.of("   ", null, null, null).prefix());
    }

    @Test
    void acceptsQueryOfExactlyEightyCharactersAfterTrim() {
        String eighty = "a".repeat(80);
        assertEquals(eighty, SearchCriteria.of("  " + eighty + "  ", null, null, null).prefix());
    }

    @Test
    void rejectsQueryLongerThanEightyCharacters() {
        assertThrows(InvalidSearchException.class,
                () -> SearchCriteria.of("a".repeat(81), null, null, null));
    }

    @Test
    void parsesCategoryExactly() {
        assertEquals(Category.TOOLS, SearchCriteria.of(null, " TOOLS ", null, null).category());
        assertNull(SearchCriteria.of(null, "  ", null, null).category());
    }

    @ParameterizedTest
    @ValueSource(strings = {"TO", "tools", "Tools", "FOOD"})
    void rejectsUnknownOrWronglyCasedCategory(String category) {
        assertThrows(InvalidSearchException.class, () -> SearchCriteria.of(null, category, null, null));
    }

    @Test
    void acceptsBoundaryPageAndSize() {
        SearchCriteria low = SearchCriteria.of(null, null, "0", "1");
        SearchCriteria high = SearchCriteria.of(null, null, "1000", "100");

        assertEquals(0, low.page());
        assertEquals(1, low.size());
        assertEquals(1000, high.page());
        assertEquals(100, high.size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "1001", "abc", "1.5", ""})
    void rejectsInvalidPage(String page) {
        assertThrows(InvalidSearchException.class, () -> SearchCriteria.of(null, null, page, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "101", "abc", "-5", ""})
    void rejectsInvalidSize(String size) {
        assertThrows(InvalidSearchException.class, () -> SearchCriteria.of(null, null, null, size));
    }
}
