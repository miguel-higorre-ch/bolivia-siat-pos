package com.lusan.fiscal.client;

import com.lusan.fiscal.client.dto.InvoiceRequest;
import com.lusan.fiscal.client.dto.InvoiceResponse;

/**
 * Strategy interface for SIAT (Bolivia SIN) electronic invoicing.
 *
 * Two implementations are provided:
 *   - MockSiatClient   → active on @Profile("dev")  — fast feedback, no SOAP
 *   - RealSiatClient   → active on @Profile("pro")  — full SOAP + P12 signing
 *
 * The InvoicingService depends only on this interface.
 * Switching from Mock to Real requires zero code changes — only
 * changing SPRING_PROFILES_ACTIVE=pro in the environment.
 *
 *   ┌─────────────────────┐
 *   │   InvoicingService  │  ← depends on interface only
 *   └────────┬────────────┘
 *            │  uses
 *    ┌───────┴────────┐
 *    │   SiatClient   │  ← this interface
 *    └──────┬─────────┘
 *     ┌─────┴──────┐
 *  Mock           Real
 * (dev)          (pro)
 */
public interface SiatClient {

    /**
     * Emit an electronic invoice to the SIAT system.
     *
     * In dev profile: returns a mock CUF after 1.5s (simulated latency).
     * In pro profile: builds XML, signs with P12, sends SOAP, returns real CUF.
     *
     * @param request  fully-populated invoice request (NIT, lines, totals, CUFD…)
     * @return         InvoiceResponse containing CUF, reception code, and status
     * @throws SiatException if the remote service rejects the invoice
     */
    InvoiceResponse emitirFactura(InvoiceRequest request);

    /**
     * Health-check: can this client reach the SIAT endpoint?
     * Used by the circuit breaker and dashboard status indicator.
     */
    default boolean isReachable() {
        return true;
    }
}
