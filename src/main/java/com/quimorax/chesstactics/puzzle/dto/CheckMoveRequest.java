package com.quimorax.chesstactics.puzzle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CheckMoveRequest(
        @NotBlank
        @Pattern(regexp = CheckMoveRequest.UCI_PATTERN,
                message = "must be a lowercase UCI move (e.g. e2e4 or e7e8q)")
        String move
) {
    static final String UCI_PATTERN = "[a-h][1-8][a-h][1-8][qrbn]?";
}
