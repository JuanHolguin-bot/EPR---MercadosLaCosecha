package com.lacosecha.erp.dto.inventario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record RecibirTrasladoRequest(
        @NotEmpty(message = "Debe confirmar las cantidades recibidas")
        @Valid
        List<ItemRecibidoRequest> detalles
) {
    public record ItemRecibidoRequest(
            @NotNull(message = "El detalle del traslado es obligatorio")
            Long detalleId,

            @NotNull(message = "La cantidad recibida es obligatoria")
            @DecimalMin(value = "0.000", message = "La cantidad recibida no puede ser negativa")
            BigDecimal cantidadRecibida
    ) {
    }
}
