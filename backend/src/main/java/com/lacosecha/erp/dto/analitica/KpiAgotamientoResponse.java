package com.lacosecha.erp.dto.analitica;

import java.math.BigDecimal;
import java.util.List;

public record KpiAgotamientoResponse(
        BigDecimal porcentaje,
        String alerta,
        long totalProductos,
        long productosEnRiesgo,
        List<ProductoRiesgo> topRiesgo
) {
    public record ProductoRiesgo(
            Long sucursalId,
            String sucursal,
            Long productoId,
            String producto,
            String categoria,
            BigDecimal stockActual,
            BigDecimal stockMinimo,
            BigDecimal faltante
    ) {
    }
}
