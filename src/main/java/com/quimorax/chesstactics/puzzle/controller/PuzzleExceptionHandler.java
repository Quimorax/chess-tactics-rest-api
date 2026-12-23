package com.quimorax.chesstactics.puzzle.controller;

import com.quimorax.chesstactics.puzzle.dto.CheckLineRequest;
import com.quimorax.chesstactics.puzzle.service.PuzzleNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Arrays;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PuzzleExceptionHandler {
    @ExceptionHandler(PuzzleNotFoundException.class)
    public ProblemDetail notFound(PuzzleNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidRequest(MethodArgumentNotValidException exception) {
        if (exception.getParameter().getParameterType() == CheckLineRequest.class) {
            return invalidLine();
        }
        return invalidMove();
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail invalidMethodArguments(HandlerMethodValidationException exception) {
        boolean invalidPagination = exception.getParameterValidationResults().stream()
                .map(result -> result.getMethodParameter().getParameterName())
                .anyMatch(this::isPaginationParameter);
        if (invalidPagination) {
            return invalidPagination();
        }
        boolean invalidLine = exception.getParameterValidationResults().stream()
                .anyMatch(result -> result.getMethodParameter().getParameterType() == CheckLineRequest.class);
        return invalidLine ? invalidLine() : invalidMove();
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail invalidParameter(MethodArgumentTypeMismatchException exception) {
        if (isPaginationParameter(exception.getName())) {
            return invalidPagination();
        }
        Class<?> requiredType = exception.getRequiredType();
        if (requiredType != null && requiredType.isEnum()) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                    "The parameter '" + exception.getName() + "' must be one of "
                            + Arrays.toString(requiredType.getEnumConstants()) + ".");
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "The puzzle id must be a positive integer.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail invalidBody() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "A valid JSON request body is required.");
    }

    private ProblemDetail invalidMove() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "The puzzle id must be positive and the move must be in lowercase UCI format (e.g. e2e4 or e7e8q).");
    }

    private ProblemDetail invalidLine() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "The moves must contain between 1 and 20 player moves in lowercase UCI format.");
    }

    private boolean isPaginationParameter(String name) {
        return "page".equals(name) || "size".equals(name);
    }

    private ProblemDetail invalidPagination() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "The page must be a non-negative integer and the size must be an integer between 1 and 100.");
    }
}
