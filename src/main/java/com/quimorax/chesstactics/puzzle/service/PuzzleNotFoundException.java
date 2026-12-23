package com.quimorax.chesstactics.puzzle.service;

public class PuzzleNotFoundException extends RuntimeException {
    public PuzzleNotFoundException(long id) {
        super("Puzzle with id " + id + " was not found");
    }
}
