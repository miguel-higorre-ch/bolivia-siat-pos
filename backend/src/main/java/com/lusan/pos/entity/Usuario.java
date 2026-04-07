package com.lusan.pos.entity;

import com.lusan.pos.enums.UserRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity @Table(name = "usuarios")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 50)
    private String username;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Column(name = "nombre_completo", nullable = false)
    private String nombreCompleto;
    @Column(nullable = false, length = 20)
//    @Builder.Default private String rol = "CAJERO";

    @Enumerated(EnumType.STRING)
    private UserRole rol;

    @Builder.Default private boolean activo = true;
    @CreationTimestamp @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
