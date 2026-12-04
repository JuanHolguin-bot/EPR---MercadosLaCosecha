package com.lacosecha.erp.dto.inventario;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AlertaInventarioResponse(
        Long inventarioSucursalId,
        Long sucursalId,
        String sucursalNombre,
        Long productoId,
        String productoNombre,
        String categoriaNombre,
        String unidadMedida,
        String tipoAlerta,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        BigDecimal stockMaximo,
        BigDecimal costoPromedio,
        BigDecimal valorInmovilizado,
        LocalDateTime fechaUltimaVenta,
        Long diasSinMovimiento
) {
}
