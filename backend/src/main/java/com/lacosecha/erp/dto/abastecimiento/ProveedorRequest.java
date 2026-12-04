package com.lacosecha.erp.dto.abastecimiento;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProveedorRequest(
        @NotBlank(message = "El NIT es obligatorio")
        @Size(max = 30, message = "El NIT no puede superar 30 caracteres")
        String nit,

        @NotBlank(message = "La razón social es obligatoria")
        @Size(max = 150, message = "La razón social no puede superar 150 caracteres")
        String razonSocial,

        @Size(max = 120, message = "El nombre de contacto no puede superar 120 caracteres")
        String contactoNombre,

        @Size(max = 30, message = "El teléfono no puede superar 30 caracteres")
        String telefono,

        @Email(message = "El email no es válido")
        @Size(max = 120, message = "El email no puede superar 120 caracteres")
        String email
) {
}
