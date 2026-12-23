package com.quimorax.chesstactics.puzzle.dto;

import com.quimorax.chesstactics.puzzle.entity.Difficulty;
import com.quimorax.chesstactics.puzzle.entity.TacticCategory;

public record PuzzleResponse(Long id, String fen, Difficulty difficulty, TacticCategory category,
                             int playerMoveCount) {
}
