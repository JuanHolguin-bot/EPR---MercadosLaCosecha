package com.lacosecha.erp.dto.inventario;

import com.lacosecha.erp.model.entity.Producto;

import java.math.BigDecimal;

public record ProductoResponse(
        Long id,
        String nombre,
        String descripcion,
        Long categoriaId,
        String categoriaNombre,
        String unidadMedida,
        BigDecimal precioVenta,
        Boolean perecedero
) {
    public static ProductoResponse fromEntity(Producto producto) {
        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getCategoria().getId(),
                producto.getCategoria().getNombre(),
                producto.getUnidadMedida(),
                producto.getPrecioVenta(),
                producto.getPerecedero()
        );
    }
}
