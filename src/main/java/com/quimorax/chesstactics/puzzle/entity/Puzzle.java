package com.quimorax.chesstactics.puzzle.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.List;

@Entity
@Table(name = "puzzles")
public class Puzzle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String fen;

    @Column(nullable = false, length = 255)
    private String solutionUci;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Difficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TacticCategory category;

    protected Puzzle() {
    }

    public Puzzle(String fen, String solutionUci, Difficulty difficulty, TacticCategory category) {
        this.fen = fen;
        this.solutionUci = solutionUci;
        this.difficulty = difficulty;
        this.category = category;
    }

    public Long getId() {
        return id;
    }

    public String getFen() {
        return fen;
    }

    public List<String> getSolutionMoves() {
        return List.of(solutionUci.split(" "));
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public TacticCategory getCategory() {
        return category;
    }
}
