package com.lacosecha.erp.dto.ventas;

import com.lacosecha.erp.model.entity.Pago;

import java.math.BigDecimal;

public record PagoVentaResponse(
        Long id,
        String metodoPago,
        BigDecimal monto,
        String referenciaPasarela,
        String estado
) {
    public static PagoVentaResponse fromEntity(Pago pago) {
        return new PagoVentaResponse(
                pago.getId(),
                pago.getMetodoPago().name(),
                pago.getMonto(),
                pago.getReferenciaPasarela(),
                pago.getEstado().name()
        );
    }
}
