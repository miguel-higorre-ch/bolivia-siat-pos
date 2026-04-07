package com.lusan.pos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

// ─── Checkout Request ────────────────────────────────────────────────────────
@Data
public class CheckoutRequest {

    @NotBlank(message = "NIT/CI del cliente es requerido")
    private String nitCliente;

    @NotBlank(message = "Nombre del cliente es requerido")
    private String nombreCliente;

    @NotEmpty(message = "El carrito no puede estar vacío")
    @Valid
    private List<CartItemRequest> items;

    @DecimalMin("0") private BigDecimal descuentoAdicional = BigDecimal.ZERO;
    @NotNull         private Integer    codigoMetodoPago   = 1;
    private String   posTerminalId = "POS-001";
    private String   cashierUserId = "CAJERO";

    @Data
    public static class CartItemRequest {
        @NotBlank                        private String     skuId;
        @NotBlank                        private String     descripcion;
        @NotNull @DecimalMin("0.01")     private BigDecimal cantidad;
        @NotNull @DecimalMin("0.01")     private BigDecimal precioUnitario;
        @DecimalMin("0")                 private BigDecimal descuento = BigDecimal.ZERO;
    }
}

