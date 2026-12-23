package com.quimorax.chesstactics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

final class PuzzleApiTestSupport {
    static final String PUZZLES = "/api/v1/puzzles";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;

    PuzzleApiTestSupport(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
    }

    JsonNode checkMove(long id, String move) throws Exception {
        return readJson(mockMvc.perform(post(PUZZLES + "/{id}/check", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(Map.of("move", move))))
                .andExpect(status().isOk()).andReturn());
    }

    JsonNode checkLine(long id, List<String> moves) throws Exception {
        return readJson(mockMvc.perform(post(PUZZLES + "/{id}/check-line", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(Map.of("moves", moves))))
                .andExpect(status().isOk()).andReturn());
    }

    long findSeedId(String fen) throws Exception {
        JsonNode puzzles = readJson(mockMvc.perform(get(PUZZLES)).andExpect(status().isOk()).andReturn());
        for (JsonNode puzzle : puzzles) {
            if (fen.equals(puzzle.path("fen").asText())) {
                return puzzle.path("id").asLong();
            }
        }
        throw new AssertionError("Seed puzzle not found: " + fen);
    }

    static void assertPuzzle(JsonNode puzzles, String fen, String difficulty, String category) {
        List<JsonNode> matches = new ArrayList<>();
        puzzles.forEach(puzzle -> {
            if (fen.equals(puzzle.path("fen").asText())) {
                matches.add(puzzle);
            }
        });
        assertEquals(1, matches.size(), "Expected exactly one seeded puzzle for FEN " + fen);
        assertEquals(difficulty, matches.get(0).path("difficulty").asText());
        assertEquals(category, matches.get(0).path("category").asText());
    }

    JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    void assertProblemDetail(MvcResult result, int expectedStatus) throws Exception {
        JsonNode body = readJson(result);
        assertEquals(expectedStatus, body.path("status").asInt());
        assertTrue(body.path("detail").isTextual(), "ProblemDetail must include a textual detail");
        assertFalse(body.path("detail").asText().isBlank());
    }
}
