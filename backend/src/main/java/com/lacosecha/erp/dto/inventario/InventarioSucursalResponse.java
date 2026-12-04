package com.lacosecha.erp.dto.inventario;

import com.lacosecha.erp.model.entity.InventarioSucursal;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventarioSucursalResponse(
        Long id,
        Long sucursalId,
        String sucursalNombre,
        Long productoId,
        String productoNombre,
        Long categoriaId,
        String categoriaNombre,
        String unidadMedida,
        BigDecimal precioVenta,
        Boolean perecedero,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        BigDecimal stockMaximo,
        BigDecimal costoPromedio,
        LocalDateTime fechaUltimaVenta
) {
    public static InventarioSucursalResponse fromEntity(InventarioSucursal inv) {
        return new InventarioSucursalResponse(
                inv.getId(),
                inv.getSucursal().getId(),
                inv.getSucursal().getNombre(),
                inv.getProducto().getId(),
                inv.getProducto().getNombre(),
                inv.getProducto().getCategoria().getId(),
                inv.getProducto().getCategoria().getNombre(),
                inv.getProducto().getUnidadMedida(),
                inv.getProducto().getPrecioVenta(),
                inv.getProducto().getPerecedero(),
                inv.getStockActual(),
                inv.getStockMinimo(),
                inv.getStockMaximo(),
                inv.getCostoPromedio(),
                inv.getFechaUltimaVenta()
        );
    }
}
