package com.lacosecha.erp.dto.abastecimiento;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CrearOrdenCompraRequest(
        @NotNull(message = "El proveedor es obligatorio")
        Long proveedorId,

        @NotNull(message = "La sucursal destino es obligatoria")
        Long sucursalDestinoId,

        @NotNull(message = "La fecha de entrega estimada es obligatoria")
        @FutureOrPresent(message = "La fecha de entrega estimada no puede ser anterior a hoy")
        LocalDate fechaEntregaEstimada,

        @NotEmpty(message = "Debe incluir al menos un producto en la orden")
        @Valid
        List<ItemOrdenCompraRequest> detalles
) {
    public record ItemOrdenCompraRequest(
            @NotNull(message = "El producto es obligatorio")
            Long productoId,

            @NotNull(message = "La cantidad solicitada es obligatoria")
            @DecimalMin(value = "0.001", message = "La cantidad solicitada debe ser mayor a cero")
            BigDecimal cantidadSolicitada,

            @DecimalMin(value = "0.00", message = "El costo unitario no puede ser negativo")
            BigDecimal costoUnitario
    ) {
    }
}
