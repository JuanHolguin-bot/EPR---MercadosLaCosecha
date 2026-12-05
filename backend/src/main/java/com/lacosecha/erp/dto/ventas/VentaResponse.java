package com.lacosecha.erp.dto.ventas;

import com.lacosecha.erp.model.entity.Venta;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VentaResponse(
        Long id,
        String numeroFactura,
        Long sucursalId,
        String sucursalNombre,
        Long sesionCajaId,
        String numeroCaja,
        Long clienteId,
        String clienteNombre,
        Long usuarioCajeroId,
        String cajeroNombre,
        LocalDateTime fechaHora,
        BigDecimal subtotal,
        BigDecimal totalImpuestos,
        BigDecimal total,
        List<DetalleVentaResponse> detalles,
        List<PagoVentaResponse> pagos
) {
    public static VentaResponse fromEntity(Venta venta) {
        return new VentaResponse(
                venta.getId(),
                venta.getNumeroFactura(),
                venta.getSucursal().getId(),
                venta.getSucursal().getNombre(),
                venta.getSesionCaja().getId(),
                venta.getSesionCaja().getNumeroCaja(),
                venta.getCliente() != null ? venta.getCliente().getId() : null,
                venta.getCliente() != null ? venta.getCliente().getNombre() : null,
                venta.getUsuarioCajero().getId(),
                venta.getUsuarioCajero().getNombre(),
                venta.getFechaHora(),
                venta.getSubtotal(),
                venta.getTotalImpuestos(),
                venta.getTotal(),
                venta.getDetalles().stream().map(DetalleVentaResponse::fromEntity).toList(),
                venta.getPagos().stream().map(PagoVentaResponse::fromEntity).toList()
        );
    }
}
