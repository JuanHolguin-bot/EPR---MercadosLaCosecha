package com.lacosecha.erp.dto.analitica;

import java.math.BigDecimal;
import java.util.List;

public record KpiVentasResponse(
        BigDecimal total,
        long facturas,
        List<VentaPorSucursal> porSucursal
) {
    public record VentaPorSucursal(
            Long sucursalId,
            String nombre,
            BigDecimal total,
            long facturas
    ) {
    }
}
