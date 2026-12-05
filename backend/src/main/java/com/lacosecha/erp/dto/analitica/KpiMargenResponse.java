package com.lacosecha.erp.dto.analitica;

import java.math.BigDecimal;
import java.util.List;

public record KpiMargenResponse(
        BigDecimal ventasBase,
        BigDecimal costoVentas,
        BigDecimal porcentaje,
        List<MargenCategoria> porCategoria
) {
    public record MargenCategoria(
            String categoria,
            BigDecimal ventas,
            BigDecimal costo,
            BigDecimal margenPorcentaje
    ) {
    }
}
