package com.lacosecha.erp.dto.ventas;

import java.math.BigDecimal;

public record ProductoPosResponse(
        Long id,
        String nombre,
        String categoriaNombre,
        String unidadMedida,
        BigDecimal precioVenta,
        BigDecimal stockActual,
        BigDecimal porcentajeImpuesto,
        boolean disponible
) {
}
