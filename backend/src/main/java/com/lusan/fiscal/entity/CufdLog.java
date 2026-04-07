package com.lusan.fiscal.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "cufd_log")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class CufdLog {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String cufd;

    @Column(name = "codigo_control", length = 100)
    private String codigoControl;

    @Column(length = 100)
    private String cuis;

    @Column(name = "fecha_vigencia")
    private LocalDateTime fechaVigencia;

    @Column(nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
