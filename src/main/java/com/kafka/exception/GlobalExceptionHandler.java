package com.kafka.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(RuntimeException.class)
  public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException exception) {

    HttpStatus status = exception.getMessage() != null
        && exception.getMessage().startsWith("Employee not found") ?
        HttpStatus.NOT_FOUND : HttpStatus.INTERNAL_SERVER_ERROR;

    return ResponseEntity.status(status).body(Map.of("message", exception.getMessage()));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException exception) {

    return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
  }
}

