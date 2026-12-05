package com.lacosecha.erp.dto.analitica;

import java.time.LocalDate;

/**
 * Filtros globales aplicados a todos los KPIs del dashboard.
 * Las fechas son inclusivas (se expanden a [desde 00:00, hasta+1 00:00)).
 */
public record AnaliticaFiltros(
        LocalDate desde,
        LocalDate hasta,
        Long sucursalId,
        Long categoriaId,
        Long proveedorId,
        int diasInactividad
) {
}
