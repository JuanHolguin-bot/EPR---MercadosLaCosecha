package com.lacosecha.erp.dto.analitica;

import java.time.LocalDateTime;

public record DashboardResponse(
        AnaliticaFiltros filtros,
        LocalDateTime generadoEn,
        KpiVentasResponse ventas,
        KpiTicketPromedioResponse ticketPromedio,
        KpiAgotamientoResponse agotamiento,
        KpiBajaRotacionResponse bajaRotacion,
        KpiMargenResponse margen,
        KpiProveedoresResponse proveedores
) {
}
