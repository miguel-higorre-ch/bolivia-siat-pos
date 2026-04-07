package com.lusan.fiscal.service;

import com.lusan.fiscal.client.SiatClient;
import com.lusan.fiscal.client.dto.InvoiceRequest;
import com.lusan.fiscal.client.dto.InvoiceResponse;
import com.lusan.fiscal.client.dto.SiatException;
import com.lusan.fiscal.entity.IssuedInvoice;
import com.lusan.fiscal.repository.CufdLogRepository;
import com.lusan.fiscal.repository.IssuedInvoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service @RequiredArgsConstructor @Slf4j
public class InvoicingService {

    private final SiatClient              siatClient;
    private final IssuedInvoiceRepository invoiceRepo;
    private final CufdLogRepository       cufdLogRepo;

    @Value("${siat.nit}") private Long nitEmisor;
    @Value("${siat.razon-social:LUSAN RETAIL S.R.L.}") private String razonSocial;

    @Transactional
    public InvoiceResponse issue(InvoiceRequest request) {
        String activeCufd = cufdLogRepo.findFirstByActivoTrueOrderByCreatedAtDesc()
            .map(c -> c.getCufd()).orElse("CUFD-MOCK-DEV");

        String activeCuis = cufdLogRepo.findFirstByActivoTrueOrderByCreatedAtDesc()
            .map(c -> c.getCuis() != null ? c.getCuis() : "CUIS-MOCK-DEV")
            .orElse("CUIS-MOCK-DEV");

        // Assign sequence number
        long nextNum = invoiceRepo.count() + 1;

        InvoiceRequest enriched = request.toBuilder()
            .nitEmisor(request.getNitEmisor() != null ? request.getNitEmisor() : nitEmisor)
            .razonSocialEmisor(request.getRazonSocialEmisor() != null
                ? request.getRazonSocialEmisor() : razonSocial)
            .fechaEmision(LocalDateTime.now())
            .cufd(activeCufd)
            .cuis(activeCuis)
            .codigoSucursal(request.getCodigoSucursal() != null ? request.getCodigoSucursal() : 0)
            .codigoPuntoVenta(request.getCodigoPuntoVenta() != null ? request.getCodigoPuntoVenta() : 0)
            .numeroFactura(nextNum)
            .build();

        InvoiceResponse response;
        try {
            response = siatClient.emitirFactura(enriched);
        } catch (SiatException ex) {
            persistInvoice(enriched, InvoiceResponse.builder()
                .status(InvoiceResponse.SiatStatus.REJECTED)
                .errorMessage(ex.getMessage()).timestamp(LocalDateTime.now()).build());
            throw ex;
        }

        persistInvoice(enriched, response);
        log.info("Invoice issued: CUF={} status={}", response.getCuf(), response.getStatus());
        return response;
    }

    private void persistInvoice(InvoiceRequest req, InvoiceResponse res) {
        invoiceRepo.save(IssuedInvoice.builder()
            .cuf(res.getCuf())
            .cufd(req.getCufd())
            .cuis(req.getCuis())
            .nitEmisor(req.getNitEmisor())
            .nitCliente(req.getNitCliente())
            .nombreCliente(req.getNombreCliente())
            .fechaEmision(req.getFechaEmision())
            .montoTotal(req.getMontoTotal() != null ? req.getMontoTotal() : BigDecimal.ZERO)
            .siatStatus(res.getStatus() != null ? res.getStatus().name() : "REJECTED")
            .codigoRecepcion(res.getCodigoRecepcion())
            .errorMessage(res.getErrorMessage())
            .contingency(res.isContingency())
            .build());
    }
}
