package com.quimorax.chesstactics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;

import static com.quimorax.chesstactics.PuzzleApiTestSupport.PUZZLES;
import static com.quimorax.chesstactics.PuzzleApiTestSupport.assertPuzzle;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class PuzzleApiIntegrationTest {
    private final MockMvc mockMvc;
    private final PuzzleApiTestSupport support;

    @Autowired
    PuzzleApiIntegrationTest(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.support = new PuzzleApiTestSupport(mockMvc, objectMapper);
    }

    @Test
    void shouldReturnSeededPuzzlesInAscendingIdOrderWithoutSolutions() throws Exception {
        JsonNode response = support.readJson(mockMvc.perform(get(PUZZLES))
                .andExpect(status().isOk()).andReturn());

        assertTrue(response.isArray());
        assertEquals(4, response.size());
        List<Long> ids = new ArrayList<>();
        for (JsonNode puzzle : response) {
            ids.add(puzzle.get("id").asLong());
            assertFalse(puzzle.has("solutionUci"), "Solutions must not be exposed by puzzle reads");
            assertFalse(puzzle.has("solution"));
            assertFalse(puzzle.has("solutionMoves"));
        }
        List<Long> sorted = ids.stream().sorted().toList();
        assertEquals(sorted, ids);

        assertPuzzle(response, "7k/8/5KQ1/8/8/8/8/8 w - - 0 1", "EASY", "MATE_IN_ONE");
        assertPuzzle(response, "6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1", "EASY", "BACK_RANK_MATE");
        assertPuzzle(response, "3q3k/8/8/4N3/8/8/8/6K1 w - - 0 1", "MEDIUM", "KNIGHT_FORK");
        assertPuzzle(response, "r5k1/5ppp/8/8/8/8/4RPPP/4R1K1 w - - 0 1", "MEDIUM", "MATE_IN_TWO");
    }

    @Test
    void shouldFetchSeededPuzzleAndCheckCorrectAndIncorrectMoves() throws Exception {
        long id = support.findSeedId("7k/8/5KQ1/8/8/8/8/8 w - - 0 1");

        JsonNode puzzle = support.readJson(mockMvc.perform(get(PUZZLES + "/{id}", id))
                .andExpect(status().isOk()).andReturn());
        assertEquals(id, puzzle.get("id").asLong());
        assertEquals("7k/8/5KQ1/8/8/8/8/8 w - - 0 1", puzzle.get("fen").asText());
        assertEquals("EASY", puzzle.get("difficulty").asText());
        assertEquals("MATE_IN_ONE", puzzle.get("category").asText());
        assertEquals(1, puzzle.get("playerMoveCount").asInt());
        assertFalse(puzzle.has("solutionUci"));

        assertTrue(support.checkMove(id, "g6g7").get("correct").asBoolean());
        assertFalse(support.checkMove(id, "g6g5").get("correct").asBoolean());
        assertFalse(support.checkMove(id, "a7a8q").get("correct").asBoolean());
    }

    @Test
    void shouldCheckEachDemoPuzzleAgainstItsOwnSolution() throws Exception {
        long backRankId = support.findSeedId("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1");
        long forkId = support.findSeedId("3q3k/8/8/4N3/8/8/8/6K1 w - - 0 1");

        assertTrue(support.checkMove(backRankId, "a1a8").get("correct").asBoolean());
        assertTrue(support.checkMove(forkId, "e5f7").get("correct").asBoolean());
        assertFalse(support.checkMove(backRankId, "e5f7").get("correct").asBoolean());
        assertFalse(support.checkMove(forkId, "a1a8").get("correct").asBoolean());
    }

    @Test
    void shouldReturnProblemDetail404ForUnknownPositivePuzzleId() throws Exception {
        MvcResult result = mockMvc.perform(get(PUZZLES + "/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound()).andReturn();
        support.assertProblemDetail(result, 404);
        MvcResult check = mockMvc.perform(post(PUZZLES + "/{id}/check", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"move\":\"g6g7\"}"))
                .andExpect(status().isNotFound()).andReturn();
        support.assertProblemDetail(check, 404);
    }

    @Test
    void shouldReturnBadRequestForNonPositiveAndMalformedIds() throws Exception {
        for (String id : List.of("0", "-1", "abc")) {
            MvcResult result = mockMvc.perform(get(PUZZLES + "/" + id))
                    .andExpect(status().isBadRequest()).andReturn();
            support.assertProblemDetail(result, 400);
            MvcResult check = mockMvc.perform(post(PUZZLES + "/" + id + "/check")
                            .contentType(MediaType.APPLICATION_JSON).content("{\"move\":\"g6g7\"}"))
                    .andExpect(status().isBadRequest()).andReturn();
            support.assertProblemDetail(check, 400);
        }
    }

    @Test
    void shouldReturnBadRequestForInvalidMoveBodies() throws Exception {
        for (String body : List.of(
                "{\"move\":\"\"}",
                "{\"move\":\"   \"}",
                "{\"move\":\"g6g\"}",
                "{\"move\":\"G6G7\"}",
                "{\"move\":\"g6g7x\"}",
                "{\"move\":\"i9g7\"}",
                "{}",
                "{\"move\":null}")) {
            MvcResult result = mockMvc.perform(post(PUZZLES + "/1/check")
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andReturn();
            support.assertProblemDetail(result, 400);
        }
    }

    @Test
    void shouldReturnBadRequestForMalformedJsonAndMissingBody() throws Exception {
        MvcResult malformed = mockMvc.perform(post(PUZZLES + "/1/check")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"move\":"))
                .andExpect(status().isBadRequest()).andReturn();
        support.assertProblemDetail(malformed, 400);

        MvcResult missing = mockMvc.perform(post(PUZZLES + "/1/check")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest()).andReturn();
        support.assertProblemDetail(missing, 400);
    }
}
