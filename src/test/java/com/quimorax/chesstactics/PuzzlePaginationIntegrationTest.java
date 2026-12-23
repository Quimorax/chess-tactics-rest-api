package com.quimorax.chesstactics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static com.quimorax.chesstactics.PuzzleApiTestSupport.PUZZLES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class PuzzlePaginationIntegrationTest {
    private final MockMvc mockMvc;
    private final PuzzleApiTestSupport support;

    @Autowired
    PuzzlePaginationIntegrationTest(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.support = new PuzzleApiTestSupport(mockMvc, objectMapper);
    }

    @Test
    void shouldReturnConsecutivePagesInAscendingIdOrderWithoutSolutions() throws Exception {
        JsonNode all = support.readJson(mockMvc.perform(get(PUZZLES))
                .andExpect(status().isOk()).andReturn());
        JsonNode first = support.readJson(mockMvc.perform(get(PUZZLES).param("page", "0").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "4"))
                .andExpect(header().string("X-Total-Pages", "2"))
                .andExpect(jsonPath("$.length()").value(3))
                .andReturn());
        JsonNode second = support.readJson(mockMvc.perform(get(PUZZLES).param("page", "1").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "4"))
                .andExpect(header().string("X-Total-Pages", "2"))
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn());

        assertEquals(all.get(0), first.get(0));
        assertEquals(all.get(1), first.get(1));
        assertEquals(all.get(2), first.get(2));
        assertEquals(all.get(3), second.get(0));
        for (JsonNode puzzle : first) {
            assertFalse(puzzle.has("solutionUci"));
            assertFalse(puzzle.has("solution"));
        }
    }

    @Test
    void shouldReturnEmptyPageBeyondLastPageWithTotalCounts() throws Exception {
        mockMvc.perform(get(PUZZLES).param("page", "2").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "4"))
                .andExpect(header().string("X-Total-Pages", "2"))
                .andExpect(content().json("[]"));
    }

    @Test
    void shouldUseDefaultPageAndSizeWhenOnlyOneParameterIsProvided() throws Exception {
        mockMvc.perform(get(PUZZLES).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "4"))
                .andExpect(header().string("X-Total-Pages", "4"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].category").value("MATE_IN_ONE"));

        mockMvc.perform(get(PUZZLES).param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Pages", "1"))
                .andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void shouldKeepUnpaginatedResponseWhenPaginationParametersAreOmittedOrEmpty() throws Exception {
        mockMvc.perform(get(PUZZLES))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("X-Total-Count"))
                .andExpect(header().doesNotExist("X-Total-Pages"))
                .andExpect(jsonPath("$.length()").value(4));

        mockMvc.perform(get(PUZZLES).param("page", "").param("size", ""))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("X-Total-Count"))
                .andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void shouldPaginateFilteredPuzzlesAndCountOnlyMatchingResults() throws Exception {
        mockMvc.perform(get(PUZZLES).param("difficulty", "EASY").param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "2"))
                .andExpect(header().string("X-Total-Pages", "2"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].category").value("BACK_RANK_MATE"));

        mockMvc.perform(get(PUZZLES).param("category", "KNIGHT_FORK").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "1"))
                .andExpect(header().string("X-Total-Pages", "1"))
                .andExpect(jsonPath("$[0].category").value("KNIGHT_FORK"));

        mockMvc.perform(get(PUZZLES).param("difficulty", "EASY")
                        .param("category", "BACK_RANK_MATE").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "1"))
                .andExpect(header().string("X-Total-Pages", "1"))
                .andExpect(jsonPath("$[0].category").value("BACK_RANK_MATE"));
    }

    @Test
    void shouldReturnZeroTotalsWhenNoPuzzlesMatchFilters() throws Exception {
        mockMvc.perform(get(PUZZLES).param("difficulty", "HARD").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "0"))
                .andExpect(header().string("X-Total-Pages", "0"))
                .andExpect(content().json("[]"));
    }

    @ParameterizedTest
    @CsvSource({
            "page, -1",
            "page, abc",
            "page, 2147483648",
            "size, 0",
            "size, -1",
            "size, 101",
            "size, abc"
    })
    void shouldReturnBadRequestForInvalidPaginationParameters(String parameter, String value) throws Exception {
        MvcResult result = mockMvc.perform(get(PUZZLES).param(parameter, value))
                .andExpect(status().isBadRequest()).andReturn();

        support.assertProblemDetail(result, 400);
        assertTrue(support.readJson(result).path("detail").asText().contains(parameter));
    }

    @Test
    void shouldReturnBadRequestWhenPageOffsetExceedsJpaLimit() throws Exception {
        MvcResult result = mockMvc.perform(get(PUZZLES).param("page", "2147483647").param("size", "100"))
                .andExpect(status().isBadRequest()).andReturn();

        support.assertProblemDetail(result, 400);
    }
}
