package com.lacosecha.erp.dto;

import com.lacosecha.erp.model.enums.RolUsuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CrearUsuarioRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120)
        String nombre,

        @NotBlank(message = "El nombre de usuario es obligatorio")
        @Size(min = 3, max = 60)
        String nombreUsuario,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, max = 100)
        String password,

        @NotNull(message = "El rol es obligatorio")
        RolUsuario rol,

        Long sucursalId
) {
}
