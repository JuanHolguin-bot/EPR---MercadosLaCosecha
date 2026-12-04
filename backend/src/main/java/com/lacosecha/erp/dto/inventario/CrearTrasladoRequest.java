package com.lacosecha.erp.dto.inventario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record CrearTrasladoRequest(
        @NotNull(message = "La sucursal de origen es obligatoria")
        Long sucursalOrigenId,

        Long sucursalDestinoId,

        @NotEmpty(message = "Debe incluir al menos un producto en el traslado")
        @Valid
        List<ItemTrasladoRequest> detalles
) {
    public record ItemTrasladoRequest(
            @NotNull(message = "El producto es obligatorio")
            Long productoId,

            @NotNull(message = "La cantidad solicitada es obligatoria")
            @DecimalMin(value = "0.001", message = "La cantidad solicitada debe ser mayor a cero")
            BigDecimal cantidadSolicitada
    ) {
    }
}
