package com.lusan.pos.controller;

import com.lusan.fiscal.client.dto.SiatException;
import com.lusan.inventory.service.InventoryService;
import com.lusan.pos.dto.CheckoutRequest;
import com.lusan.pos.dto.CheckoutResponse;
import com.lusan.pos.service.CheckoutService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * POS checkout controller.
 *
 * Exposes:
 *   POST /api/pos/checkout          → finalize a sale, emit SIAT invoice
 *   GET  /api/pos/health            → liveness check for the POS module
 *
 * Error handling: SiatException (invoice rejected) returns 422 UNPROCESSABLE_ENTITY
 * so the POS frontend can distinguish SIAT errors from 500s.
 */
@RestController
@RequestMapping("/api/pos")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "POS", description = "Point of Sale — checkout and invoice emission")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class InvoiceController {

    private final CheckoutService checkoutService;

    /**
     * Finalise a sale.
     *
     * This is the endpoint the React CheckoutComponent calls.
     * Response includes the CUF (Código Único de Factura) returned by SIAT.
     *
     * Flow (managed by CheckoutService):
     *   1. Build sale entity
     *   2. Call MockSiatClient (dev) or RealSiatClient (pro) → get CUF
     *   3. ONLY IF invoice succeeded → decrement stock
     *   4. Return {saleId, cuf, siatStatus, montoTotal, …}
     */
    @PostMapping("/checkout")
    @Operation(
        summary  = "Finalizar venta",
        description = "Emits a SIAT electronic invoice and decrements stock in a single transaction."
    )
    public ResponseEntity<CheckoutResponse> checkout(
            @Valid @RequestBody CheckoutRequest request) {

        log.info("POST /api/pos/checkout — terminal={} client={}",
                 request.getPosTerminalId(), request.getNitCliente());

        CheckoutResponse response = checkoutService.checkout(request);
        return ResponseEntity.ok(response);
    }

    /** Liveness check — useful for the frontend connectivity badge */
    @GetMapping("/health")
    @Operation(summary = "POS health check")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "module", "POS",
            "profile", System.getProperty("spring.profiles.active", "dev")
        ));
    }

    // ── Exception handlers ────────────────────────────────────────────────────

    @ExceptionHandler(SiatException.class)
    public ResponseEntity<Map<String, Object>> handleSiatException(SiatException ex) {
        log.error("SIAT rejection: {} [{}]", ex.getMessage(), ex.getErrorCode());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(Map.of(
            "success",   false,
            "errorCode", ex.getErrorCode(),
            "message",   ex.getMessage()
        ));
    }

    @ExceptionHandler(InventoryService.InsufficientStockException.class)
    public ResponseEntity<Map<String, Object>> handleStockException(
            InventoryService.InsufficientStockException ex) {
        log.warn("Insufficient stock: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
            "success",   false,
            "errorCode", "INSUFFICIENT_STOCK",
            "message",   ex.getMessage()
        ));
    }
}
