package com.lusan.pos.service;

import com.lusan.fiscal.client.dto.InvoiceRequest;
import com.lusan.fiscal.client.dto.InvoiceResponse;
import com.lusan.fiscal.client.dto.SiatException;
import com.lusan.fiscal.service.InvoicingService;
import com.lusan.inventory.service.InventoryService;
import com.lusan.pos.dto.CheckoutRequest;
import com.lusan.pos.dto.CheckoutResponse;
import com.lusan.pos.entity.Sale;
import com.lusan.pos.entity.SaleLine;
import com.lusan.pos.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * POS Checkout orchestrator — the heart of the transactional saga.
 *
 * SEQUENCE (all inside ONE @Transactional boundary):
 *
 *   1. Build and persist the Sale entity (status=PENDING)
 *   2. Issue invoice via InvoicingService → SiatClient strategy
 *      ↳ MockSiatClient (dev):  1.5s sleep, returns mock CUF
 *      ↳ RealSiatClient (pro):  real SOAP call to SIN
 *   3. IF invoice SUCCESS → decrementStock (InventoryService)
 *      IF invoice REJECTED → throw SiatException → rollback
 *   4. Mark sale COMPLETED with CUF
 *   5. Return CheckoutResponse with CUF to the controller/frontend
 *
 * GUARANTEE: Stock is ONLY decremented after a successful invoice response.
 * If anything fails after step 2, the @Transactional annotation rolls back
 * the entire DB transaction — sale stays PENDING, stock stays intact.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CheckoutService {

    private final InvoicingService  invoicingService;
    private final InventoryService  inventoryService;
    private final SaleRepository    saleRepo;

    @Value("${siat.nit}")
    private Long nitEmisor;

    private static final Long DEFAULT_LOCATION = 0L;

    @Transactional
    public CheckoutResponse checkout(CheckoutRequest req) {
        log.info("Checkout started — terminal={} client={} items={}",
                 req.getPosTerminalId(), req.getNitCliente(), req.getItems().size());

        // ── 1. Build sale ─────────────────────────────────────────────────────
        Sale sale = buildSale(req);
        saleRepo.save(sale);

        // ── 2. Build invoice request for SIAT ─────────────────────────────────
        InvoiceRequest invoiceReq = buildInvoiceRequest(req, sale);

        // ── 3. Call SIAT strategy (Mock or Real) ──────────────────────────────
        // Virtual thread parks during the 1.5s mock delay — no platform thread wasted.
        InvoiceResponse invoiceResp;
        try {
            invoiceResp = invoicingService.issue(invoiceReq);
        } catch (SiatException ex) {
            log.error("SIAT rejected invoice for sale {} — rolling back. Reason: {}",
                      sale.getId(), ex.getMessage());
            // @Transactional rollback triggered — sale stays PENDING, no stock change
            throw ex;
        }

        if (invoiceResp.getStatus() == InvoiceResponse.SiatStatus.REJECTED) {
            throw new SiatException("Invoice rejected: " + invoiceResp.getErrorMessage());
        }

        // ── 4. Stock decrement — ONLY reached after confirmed invoice ─────────
        List<InventoryService.StockDecrement> decrements = req.getItems().stream()
            .map(item -> new InventoryService.StockDecrement(
                item.getSkuId(),
                item.getCantidad().intValue()
            ))
            .toList();

        inventoryService.decrementStock(decrements, DEFAULT_LOCATION);
        log.info("Stock decremented for {} SKUs — sale confirmed", decrements.size());

        // ── 5. Complete the sale ───────────────────────────────────────────────
        sale.complete(invoiceResp.getCuf(), invoiceResp.getCodigoRecepcion(),
                      invoiceResp.getStatus().name());
        saleRepo.save(sale);

        log.info("Checkout completed — saleId={} CUF={} status={}",
                 sale.getId(), invoiceResp.getCuf(), invoiceResp.getStatus());

        return CheckoutResponse.builder()
            .saleId(sale.getId())
            .cuf(invoiceResp.getCuf())
            .codigoRecepcion(invoiceResp.getCodigoRecepcion())
            .siatStatus(invoiceResp.getStatus().name())
            .montoTotal(sale.getMontoTotal())
            .nombreCliente(sale.getNombreCliente())
            .fechaEmision(LocalDateTime.now())
            .contingency(invoiceResp.isContingency())
            .message(invoiceResp.isContingency()
                ? "Venta registrada en modo contingencia. Factura pendiente de envío a SIN."
                : "Venta completada exitosamente.")
            .build();
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private Sale buildSale(CheckoutRequest req) {
        BigDecimal total = req.getItems().stream()
            .map(i -> i.getPrecioUnitario()
                        .multiply(i.getCantidad())
                        .subtract(i.getDescuento()))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .subtract(req.getDescuentoAdicional());

        Sale sale = Sale.builder()
            .posTerminalId(req.getPosTerminalId())
            .cashierUserId(req.getCashierUserId())
            .nitCliente(req.getNitCliente())
            .nombreCliente(req.getNombreCliente())
            .montoTotal(total)
            .descuentoAdicional(req.getDescuentoAdicional())
            .codigoMetodoPago(req.getCodigoMetodoPago())
            .build();

        req.getItems().forEach(item -> {
            BigDecimal sub = item.getPrecioUnitario()
                                 .multiply(item.getCantidad())
                                 .subtract(item.getDescuento());
            sale.addLine(SaleLine.builder()
                .skuId(item.getSkuId())
                .descripcion(item.getDescripcion())
                .cantidad(item.getCantidad())
                .precioUnitario(item.getPrecioUnitario())
                .montoDescuento(item.getDescuento())
                .subTotal(sub)
                .build());
        });

        return sale;
    }

    private InvoiceRequest buildInvoiceRequest(CheckoutRequest req, Sale sale) {
        List<InvoiceRequest.InvoiceLineItem> lineas = req.getItems().stream()
            .map(item -> InvoiceRequest.InvoiceLineItem.builder()
                .skuId(item.getSkuId())
                .descripcion(item.getDescripcion())
                .cantidad(item.getCantidad())
                .precioUnitario(item.getPrecioUnitario())
                .descuento(item.getDescuento())
                .subTotal(item.getPrecioUnitario()
                               .multiply(item.getCantidad())
                               .subtract(item.getDescuento()))
                .codigoProducto(item.getSkuId())
                .codigoProductoSin("99900")
                .build())
            .toList();

        return InvoiceRequest.builder()
            .nitEmisor(nitEmisor)
            .razonSocialEmisor("LUSAN RETAIL S.R.L.")
            .nitCliente(req.getNitCliente())
            .nombreCliente(req.getNombreCliente())
            .fechaEmision(LocalDateTime.now())
            .codigoMetodoPago(req.getCodigoMetodoPago())
            .codigoSucursal(0)
            .codigoPuntoVenta(0)
            .lineas(lineas)
            .montoTotal(sale.getMontoTotal())
            .descuentoAdicional(req.getDescuentoAdicional())
            .build();
    }
}
