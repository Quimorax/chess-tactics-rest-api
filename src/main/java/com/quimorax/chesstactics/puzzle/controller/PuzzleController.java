package com.quimorax.chesstactics.puzzle.controller;

import com.quimorax.chesstactics.puzzle.dto.CheckLineRequest;
import com.quimorax.chesstactics.puzzle.dto.CheckLineResponse;
import com.quimorax.chesstactics.puzzle.dto.CheckMoveRequest;
import com.quimorax.chesstactics.puzzle.dto.CheckMoveResponse;
import com.quimorax.chesstactics.puzzle.dto.PuzzleResponse;
import com.quimorax.chesstactics.puzzle.entity.Difficulty;
import com.quimorax.chesstactics.puzzle.entity.TacticCategory;
import com.quimorax.chesstactics.puzzle.service.PuzzleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/puzzles")
public class PuzzleController {
    private static final int DEFAULT_PAGE_SIZE = 10;

    private final PuzzleService service;

    public PuzzleController(PuzzleService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<PuzzleResponse>> getAll(
            @RequestParam(name = "difficulty", required = false) Difficulty difficulty,
            @RequestParam(name = "category", required = false) TacticCategory category,
            @RequestParam(name = "page", required = false) @PositiveOrZero Integer page,
            @RequestParam(name = "size", required = false) @Min(1) @Max(100) Integer size) {
        Pageable pageable = createPageable(page, size);
        Page<PuzzleResponse> puzzles = service.getAll(difficulty, category, pageable);

        if (pageable.isUnpaged()) {
            return ResponseEntity.ok(puzzles.getContent());
        }
        return ResponseEntity.ok()
                .header("X-Total-Count", Long.toString(puzzles.getTotalElements()))
                .header("X-Total-Pages", Integer.toString(puzzles.getTotalPages()))
                .body(puzzles.getContent());
    }

    @GetMapping("/{id}")
    public PuzzleResponse getById(@PathVariable @Positive long id) {
        return service.getById(id);
    }

    @PostMapping("/{id}/check")
    public CheckMoveResponse check(@PathVariable @Positive long id, @Valid @RequestBody CheckMoveRequest request) {
        return service.check(id, request.move());
    }

    @PostMapping("/{id}/check-line")
    public CheckLineResponse checkLine(@PathVariable @Positive long id, @Valid @RequestBody CheckLineRequest request) {
        return service.checkLine(id, request.moves());
    }

    private Pageable createPageable(Integer page, Integer size) {
        Sort sort = Sort.by("id");
        if (page == null && size == null) {
            return Pageable.unpaged(sort);
        }
        PageRequest pageable = PageRequest.of(page == null ? 0 : page, size == null ? DEFAULT_PAGE_SIZE : size, sort);
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The requested page offset is too large.");
        }
        return pageable;
    }
}
