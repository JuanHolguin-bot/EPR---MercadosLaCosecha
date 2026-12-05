package com.lacosecha.erp.dto.ventas;

import com.lacosecha.erp.model.entity.Cliente;

import java.time.LocalDate;

public record ClienteResponse(
        Long id,
        String tipoDocumento,
        String numeroDocumento,
        String nombre,
        String telefono,
        String email,
        LocalDate fechaPrimerVenta
) {
    public static ClienteResponse fromEntity(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getTipoDocumento(),
                cliente.getNumeroDocumento(),
                cliente.getNombre(),
                cliente.getTelefono(),
                cliente.getEmail(),
                cliente.getFechaPrimerVenta()
        );
    }
}
