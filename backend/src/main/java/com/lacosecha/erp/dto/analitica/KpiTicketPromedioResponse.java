package com.lacosecha.erp.dto.analitica;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record KpiTicketPromedioResponse(
        BigDecimal valor,
        List<PuntoTendencia> tendencia
) {
    public record PuntoTendencia(
            LocalDate fecha,
            BigDecimal total,
            long facturas,
            BigDecimal ticketPromedio
    ) {
    }
}
