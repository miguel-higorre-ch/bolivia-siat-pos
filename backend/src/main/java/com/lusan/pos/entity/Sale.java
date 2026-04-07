package com.lusan.pos.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sales")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Sale {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pos_terminal_id")
    private String posTerminalId;

    @Column(name = "cashier_user_id", length = 100)
    private String cashierUserId;

    @Column(name = "nit_cliente", length = 20)
    private String nitCliente;

    @Column(name = "nombre_cliente", length = 200)
    private String nombreCliente;

    @Column(name = "monto_total", precision = 15, scale = 2)
    private BigDecimal montoTotal;

    @Column(name = "descuento_adicional", precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal descuentoAdicional = BigDecimal.ZERO;

    @Column(name = "codigo_metodo_pago")
    @Builder.Default
    private Integer codigoMetodoPago = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SaleStatus status = SaleStatus.PENDING;

    @Column(name = "cuf", length = 100)
    private String cuf;

    @Column(name = "codigo_recepcion", length = 100)
    private String codigoRecepcion;

    @Column(name = "siat_status", length = 20)
    private String siatStatus;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL,
               orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<SaleLine> lines = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public void addLine(SaleLine line) {
        line.setSale(this);
        this.lines.add(line);
    }

    public void complete(String cuf, String codigoRecepcion, String siatStatus) {
        this.cuf = cuf;
        this.codigoRecepcion = codigoRecepcion;
        this.siatStatus = siatStatus;
        this.status = SaleStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
    }

    public enum SaleStatus { PENDING, COMPLETED, FAILED, REFUNDED }
}
