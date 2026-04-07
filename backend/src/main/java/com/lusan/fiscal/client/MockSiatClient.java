package com.lusan.fiscal.client;

import com.lusan.fiscal.client.dto.InvoiceRequest;
import com.lusan.fiscal.client.dto.InvoiceResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Strategy: MOCK SIAT implementation — active on @Profile("dev").
 *
 * Simulates the real SIAT SOAP service with:
 *   - 1.5s Thread.sleep  → mimics SOAP network round-trip latency
 *   - Hardcoded CUF format that matches SIN spec prefix
 *   - ~5% simulated rejection rate for realistic testing
 *
 * Because spring.threads.virtual.enabled=true, Thread.sleep() here
 * parks the virtual thread cheaply — the carrier thread is released
 * to handle other requests during the sleep.
 */
@Component
@Profile("dev")
@Slf4j
public class MockSiatClient implements SiatClient {

    private static final String MOCK_NIT     = "0001234567890";
    private static final String MOCK_RECEIPT = "REC-MOCK-";
    private static final DateTimeFormatter CUF_DT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    public InvoiceResponse emitirFactura(InvoiceRequest req) {
        log.info("[MOCK-SIAT] Emitting invoice for client NIT={} total={}",
                req.getNitCliente(), req.getMontoTotal());

        // ── Simulate network latency (1.5 seconds) ────────────────────────
        // Virtual thread parks here — zero platform thread cost.
        try {
            Thread.sleep(1_500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Invoice emission interrupted", e);
        }

        // ── Simulate ~5% SIAT rejection for realistic error-path testing ──
        if (ThreadLocalRandom.current().nextInt(100) < 5) {
            log.warn("[MOCK-SIAT] Simulated rejection for NIT={}", req.getNitCliente());
            return InvoiceResponse.builder()
                    .status(InvoiceResponse.SiatStatus.REJECTED)
                    .errorMessage("Simulación: NIT del cliente no registrado en padrón")
                    .timestamp(LocalDateTime.now())
                    .build();
        }

        // ── Build a realistic-looking CUF ─────────────────────────────────
        // Real format: NIT(13) + DateTime(14) + Sucursal(4) + Modalidad(2) + ... + Control
        String cuf = buildMockCuf(req);
        String codigoRecepcion = MOCK_RECEIPT + UUID.randomUUID().toString().toUpperCase().substring(0, 8);

        log.info("[MOCK-SIAT] Invoice accepted. CUF={} Reception={}", cuf, codigoRecepcion);

        return InvoiceResponse.sent(cuf, codigoRecepcion);
    }

    @Override
    public boolean isReachable() {
        return true; // mock is always "reachable"
    }

    // ── CUF builder (matches SIN format for visual authenticity) ─────────────
    private String buildMockCuf(InvoiceRequest req) {
        String nitPart    = String.format("%013d", req.getNitEmisor());
        String dtPart     = LocalDateTime.now().format(CUF_DT);
        String sucursal   = String.format("%04d", req.getCodigoSucursal());
        String modality   = "02"; // 02 = Electronic Online
        String emission   = "01"; // 01 = Online
        String docType    = "01"; // 01 = Standard invoice
        String puntoVenta = String.format("%04d", req.getCodigoPuntoVenta());
        String sequence   = String.format("%010d",
                ThreadLocalRandom.current().nextLong(1, 9_999_999_999L));
        String leyenda    = "1";
        String control    = String.valueOf(
                (nitPart + dtPart + sequence).chars().sum() % 11);

        return nitPart + dtPart + sucursal + modality + emission
                + docType + puntoVenta + sequence + leyenda + control;
    }
}
