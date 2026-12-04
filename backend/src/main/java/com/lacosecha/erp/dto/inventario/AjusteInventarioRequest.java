package com.lacosecha.erp.dto.inventario;

import com.lacosecha.erp.model.enums.TipoMovimientoInventario;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AjusteInventarioRequest(
        @NotNull(message = "El inventario de sucursal es obligatorio")
        Long inventarioSucursalId,

        @NotNull(message = "El tipo de movimiento es obligatorio")
        TipoMovimientoInventario tipoMovimiento,

        @NotNull(message = "La cantidad es obligatoria")
        @DecimalMin(value = "0.000", message = "La cantidad no puede ser negativa")
        BigDecimal cantidad,

        @NotBlank(message = "El motivo del ajuste es obligatorio")
        @Size(max = 255, message = "El motivo no puede superar 255 caracteres")
        String motivo
) {
}
