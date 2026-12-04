package com.lacosecha.erp.dto.abastecimiento;

import com.lacosecha.erp.model.entity.Proveedor;

public record ProveedorResponse(
        Long id,
        String nit,
        String razonSocial,
        String contactoNombre,
        String telefono,
        String email,
        long productosAsociados
) {
    public static ProveedorResponse fromEntity(Proveedor proveedor, long productosAsociados) {
        return new ProveedorResponse(
                proveedor.getId(),
                proveedor.getNit(),
                proveedor.getRazonSocial(),
                proveedor.getContactoNombre(),
                proveedor.getTelefono(),
                proveedor.getEmail(),
                productosAsociados
        );
    }
}
