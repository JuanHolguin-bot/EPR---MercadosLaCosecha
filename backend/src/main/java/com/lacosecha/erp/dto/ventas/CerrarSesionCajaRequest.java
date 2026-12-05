package com.lacosecha.erp.dto.ventas;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CerrarSesionCajaRequest(
        @NotNull(message = "El efectivo declarado es obligatorio")
        @DecimalMin(value = "0.00", message = "El efectivo declarado no puede ser negativo")
        BigDecimal efectivoDeclarado
) {
}
