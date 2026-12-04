package com.lacosecha.erp.dto.abastecimiento;

import com.lacosecha.erp.model.entity.ProductoProveedor;

import java.math.BigDecimal;

public record ProductoProveedorResponse(
        Long id,
        Long proveedorId,
        String proveedorRazonSocial,
        Long productoId,
        String productoNombre,
        String unidadMedida,
        BigDecimal precioCompra,
        Integer tiempoEntregaPactadoDias
) {
    public static ProductoProveedorResponse fromEntity(ProductoProveedor asociacion) {
        return new ProductoProveedorResponse(
                asociacion.getId(),
                asociacion.getProveedor().getId(),
                asociacion.getProveedor().getRazonSocial(),
                asociacion.getProducto().getId(),
                asociacion.getProducto().getNombre(),
                asociacion.getProducto().getUnidadMedida(),
                asociacion.getPrecioCompra(),
                asociacion.getTiempoEntregaPactadoDias()
        );
    }
}
