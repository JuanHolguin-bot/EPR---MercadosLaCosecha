package com.lacosecha.erp.dto.ventas;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank(message = "El tipo de documento es obligatorio")
        @Size(max = 20)
        String tipoDocumento,

        @NotBlank(message = "El número de documento es obligatorio")
        @Size(max = 30)
        String numeroDocumento,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150)
        String nombre,

        @Size(max = 30)
        String telefono,

        @Email(message = "El correo no es válido")
        @Size(max = 120)
        String email
) {
}
