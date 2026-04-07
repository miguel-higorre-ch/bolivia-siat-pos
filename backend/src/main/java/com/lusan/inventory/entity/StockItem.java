package com.lusan.inventory.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "stock_items",
    indexes = { @Index(name = "idx_stock_sku_loc", columnList = "sku_id,location_id", unique = true),
                @Index(name = "idx_stock_barcode", columnList = "codigo_barra") })
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class StockItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "sku_id", nullable = false, length = 50) private String skuId;
    @Column(nullable = false, length = 200) private String nombre;
    @Column(length = 100) private String categoria;
    @Column(name = "codigo_barra", length = 50) private String codigoBarra;
    @Column(name = "location_id", nullable = false) @Builder.Default private Long locationId = 0L;
    @Column(nullable = false) private Integer cantidad;
    @Column(name = "precio_venta", precision = 15, scale = 2) private java.math.BigDecimal precioVenta;
    @Column(name = "precio_costo", precision = 15, scale = 2) private java.math.BigDecimal precioCosto;
    @Version private Long version;
}
