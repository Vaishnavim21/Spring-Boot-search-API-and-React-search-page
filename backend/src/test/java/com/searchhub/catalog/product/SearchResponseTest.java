package com.searchhub.catalog.product;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class SearchResponseTest {

    private static SearchResponse response(long total, int size) {
        return SearchResponse.of(List.of(), 0, size, total);
    }

    @Test
    void totalPagesIsZeroWhenNothingMatches() {
        assertEquals(0, response(0, 20).totalPages());
    }

    @Test
    void totalPagesRoundsUp() {
        assertEquals(2, response(3, 2).totalPages());
        assertEquals(1, response(20, 20).totalPages());
        assertEquals(2, response(21, 20).totalPages());
        assertEquals(1, response(1, 100).totalPages());
    }

    @Test
    void handlesTheFullSeedSize() {
        assertEquals(501, response(50_007, 100).totalPages());
    }
}
