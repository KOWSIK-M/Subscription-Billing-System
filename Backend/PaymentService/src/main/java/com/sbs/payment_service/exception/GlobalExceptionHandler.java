package com.sbs.payment_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    //Payment Not Found
    @ExceptionHandler(PaymentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(PaymentNotFoundException ex) {

        return new ResponseEntity<>(
                new ErrorResponse(ex.getMessage(), 404, LocalDateTime.now()),
                HttpStatus.NOT_FOUND
        );
    }

    //Duplicate Payment
    @ExceptionHandler(DuplicatePaymentException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DuplicatePaymentException ex) {

        return new ResponseEntity<>(
                new ErrorResponse(ex.getMessage(), 409, LocalDateTime.now()),
                HttpStatus.CONFLICT
        );
    }

    // Invalid Payment
    @ExceptionHandler(InvalidPaymentMethodException.class)
    public ResponseEntity<ErrorResponse> handleInvalid(InvalidPaymentMethodException ex) {

        return new ResponseEntity<>(
                new ErrorResponse(ex.getMessage(), 400, LocalDateTime.now()),
                HttpStatus.BAD_REQUEST
        );
    }

    // Access Denied — authenticated but wrong role (via gateway header check)
    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(SecurityException ex) {
        return new ResponseEntity<>(
                new ErrorResponse("Access denied: you do not have permission to perform this action", 403, LocalDateTime.now()),
                HttpStatus.FORBIDDEN
        );
    }

    // Generic Exception (fallback)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {

        return new ResponseEntity<>(
                new ErrorResponse(ex.getMessage(), 500, LocalDateTime.now()),
                HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}