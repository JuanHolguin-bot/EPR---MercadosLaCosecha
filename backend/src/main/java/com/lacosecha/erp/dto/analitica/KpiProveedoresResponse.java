package com.lacosecha.erp.dto.analitica;

import java.math.BigDecimal;
import java.util.List;

public record KpiProveedoresResponse(
        BigDecimal cumplimiento,
        long ordenesRecibidas,
        long ordenesATiempo,
        List<ProveedorCumplimiento> porProveedor
) {
    public record ProveedorCumplimiento(
            Long proveedorId,
            String razonSocial,
            long recibidas,
            long aTiempo,
            BigDecimal cumplimiento
    ) {
    }
}
