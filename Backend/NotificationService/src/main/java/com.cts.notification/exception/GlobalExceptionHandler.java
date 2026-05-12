package com.cts.notification.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // NotificationService has no Spring Security — access control is done via gateway headers.
    // This catches any IllegalArgumentException re-thrown as access denied signal.
    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<?> handleAccessDenied(SecurityException ex) {
        return ResponseEntity
                .status(403)
                .body(Map.of("error", "Access denied: you do not have permission to perform this action"));
    }

    @ExceptionHandler(TemplateNotFoundException.class)
    public ResponseEntity<?> handleNotFound(TemplateNotFoundException ex) {
        return ResponseEntity
                .status(404)
                .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidation(MethodArgumentNotValidException ex) {
        String error = ex.getBindingResult()
                .getFieldErrors()
                .get(0)
                .getDefaultMessage();

        return ResponseEntity
                .status(400)
                .body(Map.of("error", error));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneral(Exception ex) {
        return ResponseEntity
                .status(500)
                .body(Map.of("error", "Internal server error"));
    }
}