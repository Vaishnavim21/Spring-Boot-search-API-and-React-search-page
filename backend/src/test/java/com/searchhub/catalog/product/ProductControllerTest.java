package com.searchhub.catalog.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    ProductSearchService service;

    @Test
    void returnsResultsInTheDocumentedShape() throws Exception {
        when(service.search(any())).thenReturn(SearchResponse.of(
                List.of(new ProductDto("FIX-001", "Alpha Drill", Category.TOOLS, 10000),
                        new ProductDto("FIX-002", "Alpha Drill", Category.TOOLS, 12000)),
                0, 2, 3));

        mvc.perform(get("/api/products/search")
                        .param("q", " ALPHA ").param("category", "TOOLS")
                        .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-001"))
                .andExpect(jsonPath("$.items[0].name").value("Alpha Drill"))
                .andExpect(jsonPath("$.items[0].category").value("TOOLS"))
                .andExpect(jsonPath("$.items[0].priceCents").value(10000))
                .andExpect(jsonPath("$.items[0].active").doesNotExist())
                .andExpect(jsonPath("$.items[0].nameKey").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void passesNormalisedCriteriaToTheService() throws Exception {
        when(service.search(any())).thenReturn(SearchResponse.of(List.of(), 0, 20, 0));

        mvc.perform(get("/api/products/search").param("q", " ALPHA ").param("category", "TOOLS"))
                .andExpect(status().isOk());

        ArgumentCaptor<SearchCriteria> captor = ArgumentCaptor.forClass(SearchCriteria.class);
        verify(service).search(captor.capture());
        assertEquals("alpha", captor.getValue().prefix());
        assertEquals(Category.TOOLS, captor.getValue().category());
        assertEquals(0, captor.getValue().page());
        assertEquals(20, captor.getValue().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "page=-1", "page=1001", "size=0", "size=101", "size=abc", "category=TO", "category=tools"})
    void rejectsInvalidParametersWith400(String queryString) throws Exception {
        mvc.perform(get("/api/products/search?" + queryString))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").isNotEmpty());

        verifyNoInteractions(service);
    }

    @Test
    void rejectsQueryLongerThanEightyCharactersWith400() throws Exception {
        mvc.perform(get("/api/products/search").param("q", "a".repeat(81)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
