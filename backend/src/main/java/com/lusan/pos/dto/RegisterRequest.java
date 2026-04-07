package com.lusan.pos.dto;

import com.lusan.pos.enums.UserRole;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "El nombre de usuario es requerido")
    private String username;

    @NotBlank(message = "El password es requerido")
    private String password;

    @NotBlank(message = "El nombre completo es requerido")
    private String nombreCompleto;

    private UserRole role; // ADMIN o CAJERO
}
