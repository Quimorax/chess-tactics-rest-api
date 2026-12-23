package com.quimorax.chesstactics.puzzle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CheckLineRequest(
        @NotEmpty
        @Size(max = 20)
        List<@NotBlank @Pattern(regexp = CheckMoveRequest.UCI_PATTERN) String> moves
) {
}
