package com.lusan.fiscal.client.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Result returned by any SiatClient implementation.
 * The InvoicingService maps this into a SaleResult for the POS layer.
 */
@Data
@Builder
public class InvoiceResponse {

    /** Código Único de Factura — the permanent invoice identifier */
    private String cuf;

    /** Reception code from SIN (null when contingency) */
    private String codigoRecepcion;

    private SiatStatus status;

    /** Timestamp of SIN acceptance (or local time in contingency) */
    private LocalDateTime timestamp;

    /** Error detail when status == REJECTED */
    private String errorMessage;

    /** True if the invoice was queued for offline contingency upload */
    private boolean contingency;

    /** CAFC code used in contingency mode */
    private String cafc;

    public enum SiatStatus {
        /** SIN accepted and registered the invoice */
        SENT,
        /** Queued for retry — SIN unreachable (contingency) */
        QUEUED_FOR_RETRY,
        /** Uploaded in a contingency batch */
        UPLOADED,
        /** SIN rejected — see errorMessage */
        REJECTED
    }

    // ── Factory helpers ───────────────────────────────────────────────────────

    public static InvoiceResponse sent(String cuf, String codigoRecepcion) {
        return InvoiceResponse.builder()
                .cuf(cuf)
                .codigoRecepcion(codigoRecepcion)
                .status(SiatStatus.SENT)
                .timestamp(LocalDateTime.now())
                .contingency(false)
                .build();
    }

    public static InvoiceResponse queued(String cuf, String cafc) {
        return InvoiceResponse.builder()
                .cuf(cuf)
                .cafc(cafc)
                .status(SiatStatus.QUEUED_FOR_RETRY)
                .timestamp(LocalDateTime.now())
                .contingency(true)
                .build();
    }
}
