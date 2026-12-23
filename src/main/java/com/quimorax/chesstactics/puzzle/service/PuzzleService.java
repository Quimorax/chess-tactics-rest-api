package com.quimorax.chesstactics.puzzle.service;

import com.quimorax.chesstactics.puzzle.dto.CheckLineResponse;
import com.quimorax.chesstactics.puzzle.dto.CheckMoveResponse;
import com.quimorax.chesstactics.puzzle.dto.PuzzleResponse;
import com.quimorax.chesstactics.puzzle.entity.Difficulty;
import com.quimorax.chesstactics.puzzle.entity.Puzzle;
import com.quimorax.chesstactics.puzzle.entity.TacticCategory;
import com.quimorax.chesstactics.puzzle.repository.PuzzleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PuzzleService {
    private final PuzzleRepository repository;

    public PuzzleService(PuzzleRepository repository) {
        this.repository = repository;
    }

    public Page<PuzzleResponse> getAll(Difficulty difficulty, TacticCategory category, Pageable pageable) {
        return findPuzzles(difficulty, category, pageable).map(this::toResponse);
    }

    public PuzzleResponse getById(long id) {
        return toResponse(findPuzzle(id));
    }

    public CheckMoveResponse check(long id, String move) {
        Puzzle puzzle = findPuzzle(id);
        return new CheckMoveResponse(puzzle.getSolutionMoves().getFirst().equals(move));
    }

    public CheckLineResponse checkLine(long id, List<String> moves) {
        List<String> solution = findPuzzle(id).getSolutionMoves();
        int playerMoveCount = playerMoveCount(solution);
        if (moves.isEmpty() || moves.size() > playerMoveCount) {
            return new CheckLineResponse(false, false, null);
        }

        for (int i = 0; i < moves.size(); i++) {
            if (!solution.get(i * 2).equals(moves.get(i))) {
                return new CheckLineResponse(false, false, null);
            }
        }

        boolean solved = moves.size() == playerMoveCount;
        String opponentMove = solved ? null : solution.get(moves.size() * 2 - 1);
        return new CheckLineResponse(true, solved, opponentMove);
    }

    private Page<Puzzle> findPuzzles(Difficulty difficulty, TacticCategory category, Pageable pageable) {
        if (difficulty != null && category != null) {
            return repository.findByDifficultyAndCategory(difficulty, category, pageable);
        }
        if (difficulty != null) {
            return repository.findByDifficulty(difficulty, pageable);
        }
        if (category != null) {
            return repository.findByCategory(category, pageable);
        }
        return repository.findAll(pageable);
    }

    private Puzzle findPuzzle(long id) {
        return repository.findById(id).orElseThrow(() -> new PuzzleNotFoundException(id));
    }

    private PuzzleResponse toResponse(Puzzle puzzle) {
        return new PuzzleResponse(puzzle.getId(), puzzle.getFen(), puzzle.getDifficulty(), puzzle.getCategory(),
                playerMoveCount(puzzle.getSolutionMoves()));
    }

    private int playerMoveCount(List<String> solution) {
        return (solution.size() + 1) / 2;
    }
}
