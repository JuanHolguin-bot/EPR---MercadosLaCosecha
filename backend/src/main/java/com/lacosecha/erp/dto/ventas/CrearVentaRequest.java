package com.lacosecha.erp.dto.ventas;

import com.lacosecha.erp.model.enums.MetodoPago;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CrearVentaRequest(
        Long clienteId,

        @NotNull(message = "El método de pago es obligatorio")
        MetodoPago metodoPago,

        @Size(max = 100, message = "La referencia de pago no puede superar 100 caracteres")
        String referenciaPasarela,

        @NotEmpty(message = "La venta debe tener al menos un producto")
        @Valid
        List<ItemVentaRequest> items
) {
}
