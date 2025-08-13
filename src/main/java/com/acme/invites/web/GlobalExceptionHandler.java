package com.acme.invites.web;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Handles global validation errors and formats them into consistent JSON responses.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        var errors = new java.util.ArrayList<Map<String, String>>();

        // Field-level violations
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.add(Map.of(
                    "field", fieldError.getField(),
                    "message", fieldError.getDefaultMessage()
            ));
        }

        // Global (class-level) violations — like @ChronologicalDates
        ex.getBindingResult().getGlobalErrors().forEach(error -> {
            errors.add(Map.of(
                    "field", "global",  // you could change this to the class name if you prefer
                    "message", error.getDefaultMessage()
            ));
        });

        return ResponseEntity.badRequest().body(Map.of("errors", errors));
    }


    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, String>> handleConstraint(ConstraintViolationException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                errors.put("field", violation.getMessage()));
        return ResponseEntity.badRequest().body(errors);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
        // Print stack trace for debugging — remove or replace with logger later
        log.error("Something happened!", ex);

        Map<String, String> error = new HashMap<>();
        error.put("error", ex.getClass().getSimpleName()); // optional: more precise info
        error.put("message", ex.getMessage());             // optional: developer-friendly
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
