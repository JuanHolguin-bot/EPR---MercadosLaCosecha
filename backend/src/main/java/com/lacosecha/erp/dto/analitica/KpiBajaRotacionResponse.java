package com.lacosecha.erp.dto.analitica;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record KpiBajaRotacionResponse(
        BigDecimal capitalInmovilizado,
        long productosSinRotacion,
        int diasInactividad,
        List<CategoriaInmovilizada> porCategoria,
        List<ProductoInmovilizado> detalle
) {
    public record CategoriaInmovilizada(
            String categoria,
            BigDecimal capital,
            long productos
    ) {
    }

    public record ProductoInmovilizado(
            Long sucursalId,
            String sucursal,
            Long productoId,
            String producto,
            String categoria,
            BigDecimal stockActual,
            BigDecimal costoPromedio,
            BigDecimal capital,
            LocalDate fechaUltimaVenta
    ) {
    }
}
