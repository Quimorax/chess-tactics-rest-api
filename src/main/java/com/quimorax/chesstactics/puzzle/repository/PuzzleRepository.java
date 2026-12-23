package com.quimorax.chesstactics.puzzle.repository;

import com.quimorax.chesstactics.puzzle.entity.Difficulty;
import com.quimorax.chesstactics.puzzle.entity.Puzzle;
import com.quimorax.chesstactics.puzzle.entity.TacticCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuzzleRepository extends JpaRepository<Puzzle, Long> {
    Page<Puzzle> findByDifficulty(Difficulty difficulty, Pageable pageable);

    Page<Puzzle> findByCategory(TacticCategory category, Pageable pageable);

    Page<Puzzle> findByDifficultyAndCategory(Difficulty difficulty, TacticCategory category, Pageable pageable);
}
