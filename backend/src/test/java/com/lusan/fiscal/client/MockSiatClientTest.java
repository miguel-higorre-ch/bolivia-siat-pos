package com.lusan.fiscal.client;

import com.lusan.fiscal.client.dto.InvoiceRequest;
import com.lusan.fiscal.client.dto.InvoiceResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

class MockSiatClientTest {

    private final MockSiatClient client = new MockSiatClient();

    private InvoiceRequest buildRequest() {
        return InvoiceRequest.builder()
            .nitEmisor(1234567890L)
            .razonSocialEmisor("LUSAN RETAIL S.R.L.")
            .nitCliente("9876543210")
            .nombreCliente("Cliente Test S.A.")
            .fechaEmision(LocalDateTime.now())
            .cufd("CUFD-TEST-001")
            .cuis("CUIS-TEST-001")
            .codigoSucursal(0)
            .codigoPuntoVenta(0)
            .codigoMetodoPago(1)
            .montoTotal(new BigDecimal("100.00"))
            .descuentoAdicional(BigDecimal.ZERO)
            .lineas(List.of(
                InvoiceRequest.InvoiceLineItem.builder()
                    .skuId("SKU-001")
                    .descripcion("Coca Cola 2L")
                    .cantidad(new BigDecimal("2"))
                    .precioUnitario(new BigDecimal("7.50"))
                    .descuento(BigDecimal.ZERO)
                    .subTotal(new BigDecimal("15.00"))
                    .build()
            ))
            .build();
    }

    @Test
    @DisplayName("emitirFactura returns a non-blank CUF on success")
    void shouldReturnCuf() {
        // Most runs succeed (95% success rate in mock)
        // Run 10 times to get at least one definitive success
        InvoiceResponse response = null;
        for (int i = 0; i < 20; i++) {
            response = client.emitirFactura(buildRequest());
            if (response.getStatus() == InvoiceResponse.SiatStatus.SENT) break;
        }

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(InvoiceResponse.SiatStatus.SENT);
        assertThat(response.getCuf()).isNotBlank();
        assertThat(response.getCodigoRecepcion()).startsWith("REC-MOCK-");
        assertThat(response.getTimestamp()).isNotNull();
    }

    @Test
    @DisplayName("CUF starts with zero-padded NIT (13 digits)")
    void cufStartsWithNit() {
        InvoiceResponse response;
        do {
            response = client.emitirFactura(buildRequest());
        } while (response.getStatus() != InvoiceResponse.SiatStatus.SENT);

        // NIT 1234567890 padded to 13 digits → "0001234567890"
        assertThat(response.getCuf()).startsWith("0001234567890");
    }

    @Test
    @DisplayName("Mock simulates ~1.5s latency (virtual thread parks cheaply)")
    void shouldCompleteWithin4Seconds() {
        long start = System.currentTimeMillis();
        client.emitirFactura(buildRequest());
        long elapsed = System.currentTimeMillis() - start;

        assertThat(elapsed).isBetween(1_400L, 3_500L);
    }

    @Test
    @DisplayName("isReachable always returns true in mock")
    void mockIsAlwaysReachable() {
        assertThat(client.isReachable()).isTrue();
    }

    @Test
    @DisplayName("100 concurrent virtual threads complete without deadlock")
    void shouldHandleConcurrentRequests() throws InterruptedException {
        int threadCount = 100;
        CountDownLatch latch      = new CountDownLatch(threadCount);
        AtomicInteger  successes  = new AtomicInteger(0);
        AtomicInteger  rejections = new AtomicInteger(0);

        // Use virtual thread executor — same as production configuration
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < threadCount; i++) {
                executor.submit(() -> {
                    try {
                        InvoiceResponse r = client.emitirFactura(buildRequest());
                        if (r.getStatus() == InvoiceResponse.SiatStatus.SENT) {
                            successes.incrementAndGet();
                        } else {
                            rejections.incrementAndGet();
                        }
                    } finally {
                        latch.countDown();
                    }
                });
            }
        }

        boolean completed = latch.await(15, TimeUnit.SECONDS);
        assertThat(completed).as("All 100 threads should complete within 15s").isTrue();
        assertThat(successes.get() + rejections.get()).isEqualTo(threadCount);
        assertThat(successes.get()).isGreaterThan(80); // ≥80% success rate expected
    }
}
