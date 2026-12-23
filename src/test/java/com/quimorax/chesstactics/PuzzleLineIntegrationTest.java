package com.quimorax.chesstactics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static com.quimorax.chesstactics.PuzzleApiTestSupport.PUZZLES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class PuzzleLineIntegrationTest {
    private static final String MATE_IN_TWO_FEN = "r5k1/5ppp/8/8/8/8/4RPPP/4R1K1 w - - 0 1";
    private static final String MATE_IN_ONE_FEN = "7k/8/5KQ1/8/8/8/8/8 w - - 0 1";
    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final PuzzleApiTestSupport support;

    @Autowired
    PuzzleLineIntegrationTest(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
        this.support = new PuzzleApiTestSupport(mockMvc, objectMapper);
    }

    @Test
    void shouldExposePlayerMoveCountWithoutRevealingSolutionLine() throws Exception {
        long id = support.findSeedId(MATE_IN_TWO_FEN);
        JsonNode puzzle = support.readJson(mockMvc.perform(get(PUZZLES + "/{id}", id))
                .andExpect(status().isOk()).andReturn());
        assertEquals(2, puzzle.get("playerMoveCount").asInt());
        assertEquals("MATE_IN_TWO", puzzle.get("category").asText());
        assertFalse(puzzle.has("solutionUci"));
        assertFalse(puzzle.has("solutionMoves"));

        JsonNode list = support.readJson(mockMvc.perform(get(PUZZLES).param("category", "MATE_IN_TWO"))
                .andExpect(status().isOk()).andReturn());
        assertEquals(1, list.size());
        assertEquals(puzzle, list.get(0));
    }

    @Test
    void shouldReturnOpponentReplyForCorrectIncompleteLine() throws Exception {
        long id = support.findSeedId(MATE_IN_TWO_FEN);
        JsonNode result = support.checkLine(id, List.of("e2e8"));

        assertTrue(result.get("correct").asBoolean());
        assertFalse(result.get("solved").asBoolean());
        assertEquals("a8e8", result.get("opponentMove").asText());
        assertEquals(3, result.size());
    }

    @Test
    void shouldSolveCompleteCorrectLineWithoutPreviousRequests() throws Exception {
        long id = support.findSeedId(MATE_IN_TWO_FEN);
        List<String> moves = List.of("e2e8", "e1e8");
        JsonNode result = support.checkLine(id, moves);

        assertTrue(result.get("correct").asBoolean());
        assertTrue(result.get("solved").asBoolean());
        assertTrue(result.get("opponentMove").isNull());
        assertEquals(result, support.checkLine(id, moves));
    }

    @Test
    void shouldRejectIncorrectAndExcessMovesWithoutRevealingOpponentReply() throws Exception {
        long id = support.findSeedId(MATE_IN_TWO_FEN);
        for (List<String> moves : List.of(
                List.of("e2e7"),
                List.of("e2e7", "e1e8"),
                List.of("e2e8", "e1e7"),
                List.of("e2e8", "a8e8"),
                List.of("e2e8", "e1e8", "g1h1"))) {
            JsonNode result = support.checkLine(id, moves);
            assertFalse(result.get("correct").asBoolean());
            assertFalse(result.get("solved").asBoolean());
            assertTrue(result.get("opponentMove").isNull());
        }
    }

    @Test
    void shouldSupportSingleMovePuzzlesThroughLineEndpoint() throws Exception {
        long id = support.findSeedId(MATE_IN_ONE_FEN);
        JsonNode result = support.checkLine(id, List.of("g6g7"));
        assertTrue(result.get("correct").asBoolean());
        assertTrue(result.get("solved").asBoolean());
        assertTrue(result.get("opponentMove").isNull());
        assertFalse(support.checkLine(id, List.of("g6g5")).get("correct").asBoolean());
    }

    @Test
    void shouldKeepLegacyCheckLimitedToFirstMoveOfMultiMovePuzzle() throws Exception {
        long id = support.findSeedId(MATE_IN_TWO_FEN);
        assertTrue(support.checkMove(id, "e2e8").get("correct").asBoolean());
        assertFalse(support.checkMove(id, "e1e8").get("correct").asBoolean());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"moves\":null}",
            "{\"moves\":[]}",
            "{\"moves\":[null]}",
            "{\"moves\":[\"\"]}",
            "{\"moves\":[\"e2e8\",\"E1E8\"]}",
            "{\"moves\":[\"i9e8\"]}",
            "{\"moves\":\"e2e8\"}",
            "{\"moves\":"
    })
    void shouldReturnBadRequestForInvalidLineBodies(String body) throws Exception {
        long id = support.findSeedId(MATE_IN_TWO_FEN);
        MvcResult result = mockMvc.perform(post(PUZZLES + "/{id}/check-line", id)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andReturn();
        support.assertProblemDetail(result, 400);
    }

    @Test
    void shouldReturnBadRequestWhenLineExceedsRequestSizeLimit() throws Exception {
        long id = support.findSeedId(MATE_IN_TWO_FEN);
        byte[] body = objectMapper.writeValueAsBytes(Map.of("moves", Collections.nCopies(21, "e2e8")));
        MvcResult result = mockMvc.perform(post(PUZZLES + "/{id}/check-line", id)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andReturn();
        support.assertProblemDetail(result, 400);
        assertTrue(support.readJson(result).path("detail").asText().contains("20"));
    }

    @Test
    void shouldReturnProblemDetailForUnknownOrInvalidPuzzleId() throws Exception {
        MvcResult unknown = mockMvc.perform(post(PUZZLES + "/{id}/check-line", Long.MAX_VALUE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"moves\":[\"e2e8\"]}"))
                .andExpect(status().isNotFound()).andReturn();
        support.assertProblemDetail(unknown, 404);

        MvcResult invalid = mockMvc.perform(post(PUZZLES + "/{id}/check-line", 0)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"moves\":[\"e2e8\"]}"))
                .andExpect(status().isBadRequest()).andReturn();
        support.assertProblemDetail(invalid, 400);
    }
}
