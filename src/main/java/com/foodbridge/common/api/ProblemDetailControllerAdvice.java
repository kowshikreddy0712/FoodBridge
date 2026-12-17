package com.foodbridge.common.api;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ProblemDetailControllerAdvice {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException exception,
                                                          HttpServletRequest request) {
        ProblemDetail problem = base(HttpStatus.BAD_REQUEST, "Validation failed",
            "Request validation failed", request);
        problem.setProperty("code", "VALIDATION_ERROR");
        problem.setProperty("errors", exception.getBindingResult().getFieldErrors().stream()
            .map(error -> {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("field", error.getField());
                item.put("message", error.getDefaultMessage());
                return item;
            })
            .toList());
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException exception,
                                                                   HttpServletRequest request) {
        ProblemDetail problem = base(HttpStatus.BAD_REQUEST, "Validation failed",
            "Request validation failed", request);
        problem.setProperty("code", "VALIDATION_ERROR");
        problem.setProperty("errors", exception.getConstraintViolations().stream()
            .map(v -> Map.of("field", v.getPropertyPath().toString(), "message", v.getMessage()))
            .toList());
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleStatus(ResponseStatusException exception,
                                                      HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        ProblemDetail problem = base(status, status.getReasonPhrase(), exception.getReason(), request);
        problem.setProperty("code", "HTTP_" + status.value());
        return ResponseEntity.status(status).body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception exception,
                                                          HttpServletRequest request) {
        ProblemDetail problem = base(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error",
            "An unexpected error occurred", request);
        problem.setProperty("code", "INTERNAL_ERROR");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
    }

    private ProblemDetail base(HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create("https://foodbridge.example/problems/" + status.value()));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        problem.setProperty("traceId", MDC.get("traceId"));
        problem.setProperty("errors", List.of());
        return problem;
    }
}
