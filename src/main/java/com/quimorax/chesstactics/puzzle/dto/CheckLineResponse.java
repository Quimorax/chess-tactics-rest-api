package com.quimorax.chesstactics.puzzle.dto;

public record CheckLineResponse(boolean correct, boolean solved, String opponentMove) {
}
