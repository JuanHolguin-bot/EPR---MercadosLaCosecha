package com.lacosecha.erp.dto.inventario;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record InventarioSucursalRequest(
        Long sucursalId,

        @NotNull(message = "El producto es obligatorio")
        Long productoId,

        @NotNull(message = "El stock mínimo es obligatorio")
        @DecimalMin(value = "0.000", message = "El stock mínimo no puede ser negativo")
        BigDecimal stockMinimo,

        @NotNull(message = "El stock máximo es obligatorio")
        @DecimalMin(value = "0.000", message = "El stock máximo no puede ser negativo")
        BigDecimal stockMaximo,

        @DecimalMin(value = "0.00", message = "El costo promedio no puede ser negativo")
        BigDecimal costoPromedio,

        @DecimalMin(value = "0.000", message = "El stock inicial no puede ser negativo")
        BigDecimal stockActual
) {
}
