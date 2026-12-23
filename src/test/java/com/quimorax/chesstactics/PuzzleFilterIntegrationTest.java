package com.quimorax.chesstactics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static com.quimorax.chesstactics.PuzzleApiTestSupport.PUZZLES;
import static com.quimorax.chesstactics.PuzzleApiTestSupport.assertPuzzle;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class PuzzleFilterIntegrationTest {
    private final MockMvc mockMvc;
    private final PuzzleApiTestSupport support;

    @Autowired
    PuzzleFilterIntegrationTest(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.support = new PuzzleApiTestSupport(mockMvc, objectMapper);
    }

    @Test
    void shouldFilterPuzzlesByDifficultyInAscendingIdOrderWithoutSolutions() throws Exception {
        JsonNode puzzles = support.readJson(mockMvc.perform(get(PUZZLES).param("difficulty", "EASY"))
                .andExpect(status().isOk()).andReturn());

        assertTrue(puzzles.isArray());
        assertEquals(2, puzzles.size());
        assertPuzzle(puzzles, "7k/8/5KQ1/8/8/8/8/8 w - - 0 1", "EASY", "MATE_IN_ONE");
        assertPuzzle(puzzles, "6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1", "EASY", "BACK_RANK_MATE");
        assertTrue(puzzles.get(0).path("id").asLong() < puzzles.get(1).path("id").asLong());
        for (JsonNode puzzle : puzzles) {
            assertFalse(puzzle.has("solutionUci"));
            assertFalse(puzzle.has("solution"));
        }
    }

    @Test
    void shouldFilterPuzzlesByCategory() throws Exception {
        mockMvc.perform(get(PUZZLES).param("category", "KNIGHT_FORK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].category").value("KNIGHT_FORK"))
                .andExpect(jsonPath("$[0].difficulty").value("MEDIUM"));
    }

    @Test
    void shouldApplyDifficultyAndCategoryFiltersTogether() throws Exception {
        mockMvc.perform(get(PUZZLES)
                        .param("difficulty", "EASY")
                        .param("category", "BACK_RANK_MATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].difficulty").value("EASY"))
                .andExpect(jsonPath("$[0].category").value("BACK_RANK_MATE"));
    }

    @Test
    void shouldReturnEmptyListWhenNoPuzzlesMatch() throws Exception {
        mockMvc.perform(get(PUZZLES).param("difficulty", "HARD"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get(PUZZLES)
                        .param("difficulty", "EASY")
                        .param("category", "KNIGHT_FORK"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void shouldTreatEmptyFiltersAsMissing() throws Exception {
        mockMvc.perform(get(PUZZLES).param("difficulty", "").param("category", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
    }

    @ParameterizedTest
    @CsvSource({
            "difficulty, UNKNOWN, EASY",
            "difficulty, easy, MEDIUM",
            "category, UNKNOWN, KNIGHT_FORK"
    })
    void shouldReturnBadRequestForInvalidFilterValues(String parameter, String value, String allowedValue)
            throws Exception {
        MvcResult result = mockMvc.perform(get(PUZZLES).param(parameter, value))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn();

        support.assertProblemDetail(result, 400);
        String detail = support.readJson(result).path("detail").asText();
        assertTrue(detail.contains(parameter));
        assertTrue(detail.contains(allowedValue));
    }
}
