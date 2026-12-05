package com.lacosecha.erp.dto.ventas;

import com.lacosecha.erp.model.entity.DetalleVenta;

import java.math.BigDecimal;

public record DetalleVentaResponse(
        Long id,
        Long productoId,
        String productoNombre,
        String categoriaNombre,
        String unidadMedida,
        BigDecimal cantidad,
        BigDecimal precioUnitario,
        BigDecimal porcentajeImpuesto,
        BigDecimal subtotal
) {
    public static DetalleVentaResponse fromEntity(DetalleVenta detalle) {
        return new DetalleVentaResponse(
                detalle.getId(),
                detalle.getProducto().getId(),
                detalle.getProducto().getNombre(),
                detalle.getProducto().getCategoria().getNombre(),
                detalle.getProducto().getUnidadMedida(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getPorcentajeImpuesto(),
                detalle.getSubtotal()
        );
    }
}
