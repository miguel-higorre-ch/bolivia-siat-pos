package com.lusan.pos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CheckoutResponse {
    private Long          saleId;
    private String        cuf;
    private String        codigoRecepcion;
    private String        siatStatus;
    private BigDecimal    montoTotal;
    private String        nombreCliente;
    private LocalDateTime fechaEmision;
    private boolean       contingency;
    private String        message;
}
