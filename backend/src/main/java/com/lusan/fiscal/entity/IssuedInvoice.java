package com.lusan.fiscal.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "issued_invoices", indexes = {
    @Index(name = "idx_inv_cuf",    columnList = "cuf",    unique = true),
    @Index(name = "idx_inv_nit",    columnList = "nit_cliente"),
    @Index(name = "idx_inv_status", columnList = "siat_status")
})
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class IssuedInvoice {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 100)
    private String cuf;

    @Column(nullable = false, length = 100)
    private String cufd;

    @Column(length = 100)
    private String cuis;

    @Column(name = "nit_emisor")
    private Long nitEmisor;

    @Column(name = "nit_cliente", length = 20)
    private String nitCliente;

    @Column(name = "nombre_cliente", length = 200)
    private String nombreCliente;

    @Column(name = "fecha_emision")
    private LocalDateTime fechaEmision;

    @Column(name = "monto_total", precision = 15, scale = 2)
    private BigDecimal montoTotal;

    @Column(name = "siat_status", length = 20)
    private String siatStatus;

    @Column(name = "codigo_recepcion", length = 100)
    private String codigoRecepcion;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "contingency")
    @Builder.Default
    private boolean contingency = false;

    @Column(name = "xml_firmado", columnDefinition = "TEXT")
    private String xmlFirmado;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
