package com.lusan;

import com.lusan.fiscal.client.dto.SiatException;
import com.lusan.inventory.service.InventoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Centralised error handling.
 * Produces consistent {success, errorCode, message, timestamp} JSON
 * for all error paths — so the React frontend only needs one error-shape.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(SiatException.class)
    public ResponseEntity<Map<String, Object>> siat(SiatException ex) {
        log.error("SIAT error [{}]: {}", ex.getErrorCode(), ex.getMessage());
        return body(HttpStatus.UNPROCESSABLE_ENTITY, ex.getErrorCode(), ex.getMessage());
    }

    @ExceptionHandler(InventoryService.InsufficientStockException.class)
    public ResponseEntity<Map<String, Object>> stock(
            InventoryService.InsufficientStockException ex) {
        log.warn("Stock error: {}", ex.getMessage());
        return body(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(e ->
            fieldErrors.put(((FieldError) e).getField(), e.getDefaultMessage()));
        Map<String, Object> body = base("VALIDATION_ERROR", "Request validation failed");
        body.put("fields", fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> general(Exception ex) {
        log.error("Unhandled exception", ex);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Error interno del servidor");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private ResponseEntity<Map<String, Object>> body(
            HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(base(code, message));
    }

    private Map<String, Object> base(String code, String message) {
        Map<String, Object> b = new HashMap<>();
        b.put("success",   false);
        b.put("errorCode", code);
        b.put("message",   message);
        b.put("timestamp", LocalDateTime.now().toString());
        return b;
    }
}
