package com.lacosecha.erp.dto;

import com.lacosecha.erp.model.entity.Sucursal;

public record SucursalResponse(
        Long id,
        String nombre,
        String direccion
) {
    public static SucursalResponse fromEntity(Sucursal sucursal) {
        return new SucursalResponse(sucursal.getId(), sucursal.getNombre(), sucursal.getDireccion());
    }
}
