package com.lusan.fiscal.client.soap;

import com.lusan.fiscal.client.dto.InvoiceRequest;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;

/**
 * Generates the CUF (Código Único de Factura) per SIN specification.
 *
 * CUF format:
 *   NIT(13) + DateTime(14) + Sucursal(4) + Modalidad(2) +
 *   TipoEmision(2) + TipoDocumento(2) + PuntoVenta(4) + NumFactura(10) +
 *   Leyenda(1) + DigControl(*)
 *
 * Verification digit uses a weighted modular-11 algorithm.
 * The CUFD codigoControl is concatenated for the final verification.
 */
@Component
public class CufGenerator {

    private static final DateTimeFormatter DT_FMT =
        DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private static final int[] WEIGHTS =
        {3, 7, 11, 13, 17, 19, 23, 29, 37, 41, 43, 47, 53, 59, 67, 71};

    public String generate(InvoiceRequest req, String codigoControl) {
        String nit       = String.format("%013d", req.getNitEmisor());
        String dateTime  = req.getFechaEmision().format(DT_FMT);
        String sucursal  = String.format("%04d", req.getCodigoSucursal());
        String modalidad = "02";  // 02 = Electronica en Linea
        String emission  = "01";  // 01 = Online
        String docType   = "01";  // 01 = Factura
        String puntoVenta = String.format("%04d", req.getCodigoPuntoVenta());
        String numFact   = String.format("%010d",
            req.getNumeroFactura() != null ? req.getNumeroFactura() : 1L);
        String leyenda   = "1";

        String base = nit + dateTime + sucursal + modalidad + emission
                    + docType + puntoVenta + numFact + leyenda;

        String control = computeVerification(base, codigoControl);
        return base + control;
    }

    private String computeVerification(String base, String codigoControl) {
        String combined = base + (codigoControl != null ? codigoControl : "");
        long sum = 0;
        for (int i = 0; i < combined.length(); i++) {
            char c = combined.charAt(i);
            int digit = Character.isDigit(c)
                ? Character.getNumericValue(c)
                : (c - 'A' + 10);
            sum += (long) digit * WEIGHTS[i % WEIGHTS.length];
        }
        return String.valueOf(sum % 11);
    }
}
