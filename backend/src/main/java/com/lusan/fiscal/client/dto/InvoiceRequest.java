package com.lusan.fiscal.client.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder(toBuilder = true)
public class InvoiceRequest {

    @NotNull  private Long nitEmisor;
    @NotBlank private String razonSocialEmisor;
    @NotBlank private String nitCliente;
    @NotBlank private String nombreCliente;
    @NotNull  private LocalDateTime fechaEmision;
    @NotBlank private String cufd;
    @NotBlank private String cuis;

    /** Auto-assigned sequence number — populated by InvoicingService */
    private Long   numeroFactura;
    private String cuf;
    private String cafc;
    private String cashierUserId;

    @Min(0) private Integer codigoSucursal;
    @Min(0) private Integer codigoPuntoVenta;
    @NotNull private Integer codigoMetodoPago;

    @NotEmpty @Valid private List<InvoiceLineItem> lineas;

    @NotNull @DecimalMin("0.01") private BigDecimal montoTotal;
    @Builder.Default private BigDecimal descuentoAdicional = BigDecimal.ZERO;

    @Data
    @Builder
    public static class InvoiceLineItem {
        @NotBlank  private String     skuId;
        @NotBlank  private String     descripcion;
        private    String     codigoProductoSin;
        private    String     codigoProducto;
        private    String     codigoActividad;
        @NotNull   @DecimalMin("0.01") private BigDecimal cantidad;
        @NotNull   @DecimalMin("0.01") private BigDecimal precioUnitario;
        @Builder.Default private BigDecimal descuento = BigDecimal.ZERO;
        @NotNull   private BigDecimal subTotal;
        @Builder.Default private Integer unidadMedida = 1;
    }
}
