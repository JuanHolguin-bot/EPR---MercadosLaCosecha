package com.lacosecha.erp.dto.ventas;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AbrirSesionCajaRequest(
        @NotBlank(message = "El número de caja es obligatorio")
        @Size(max = 20, message = "El número de caja no puede superar 20 caracteres")
        String numeroCaja,

        @NotNull(message = "El monto inicial es obligatorio")
        @DecimalMin(value = "0.00", message = "El monto inicial no puede ser negativo")
        BigDecimal montoInicial
) {
}
