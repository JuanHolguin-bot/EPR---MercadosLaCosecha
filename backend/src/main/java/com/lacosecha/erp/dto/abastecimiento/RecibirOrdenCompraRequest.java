package com.lacosecha.erp.dto.abastecimiento;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record RecibirOrdenCompraRequest(
        String observacionesRecepcion,

        @NotEmpty(message = "Debe confirmar las cantidades recibidas")
        @Valid
        List<ItemRecepcionRequest> detalles
) {
    public record ItemRecepcionRequest(
            @NotNull(message = "El detalle de la orden es obligatorio")
            Long detalleId,

            @NotNull(message = "La cantidad recibida es obligatoria")
            @DecimalMin(value = "0.000", message = "La cantidad recibida no puede ser negativa")
            BigDecimal cantidadEntrega
    ) {
    }
}
