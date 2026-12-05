package com.lacosecha.erp.dto.ventas;

import com.lacosecha.erp.model.entity.Venta;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VentaResumenResponse(
        Long id,
        String numeroFactura,
        Long sucursalId,
        String sucursalNombre,
        Long sesionCajaId,
        String numeroCaja,
        String clienteNombre,
        String cajeroNombre,
        LocalDateTime fechaHora,
        BigDecimal total,
        String metodoPago
) {
    public static VentaResumenResponse fromEntity(Venta venta, String metodoPago) {
        return new VentaResumenResponse(
                venta.getId(),
                venta.getNumeroFactura(),
                venta.getSucursal().getId(),
                venta.getSucursal().getNombre(),
                venta.getSesionCaja().getId(),
                venta.getSesionCaja().getNumeroCaja(),
                venta.getCliente() != null ? venta.getCliente().getNombre() : null,
                venta.getUsuarioCajero().getNombre(),
                venta.getFechaHora(),
                venta.getTotal(),
                metodoPago
        );
    }
}
