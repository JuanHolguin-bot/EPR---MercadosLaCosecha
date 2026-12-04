package com.lacosecha.erp.dto.inventario;

import com.lacosecha.erp.model.entity.MovimientoInventario;
import com.lacosecha.erp.model.enums.TipoMovimientoInventario;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoInventarioResponse(
        Long id,
        Long inventarioSucursalId,
        Long sucursalId,
        String sucursalNombre,
        Long productoId,
        String productoNombre,
        Long usuarioId,
        String usuarioNombre,
        TipoMovimientoInventario tipoMovimiento,
        BigDecimal cantidad,
        BigDecimal stockAnterior,
        BigDecimal stockNuevo,
        String motivo,
        LocalDateTime fechaHora
) {
    public static MovimientoInventarioResponse fromEntity(MovimientoInventario mov) {
        return new MovimientoInventarioResponse(
                mov.getId(),
                mov.getInventarioSucursal().getId(),
                mov.getInventarioSucursal().getSucursal().getId(),
                mov.getInventarioSucursal().getSucursal().getNombre(),
                mov.getInventarioSucursal().getProducto().getId(),
                mov.getInventarioSucursal().getProducto().getNombre(),
                mov.getUsuario().getId(),
                mov.getUsuario().getNombre(),
                mov.getTipoMovimiento(),
                mov.getCantidad(),
                mov.getStockAnterior(),
                mov.getStockNuevo(),
                mov.getMotivo(),
                mov.getFechaHora()
        );
    }
}
