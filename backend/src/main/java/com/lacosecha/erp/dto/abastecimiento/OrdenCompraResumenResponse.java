package com.lacosecha.erp.dto.abastecimiento;

import com.lacosecha.erp.model.entity.OrdenCompra;
import com.lacosecha.erp.model.enums.EstadoOrdenCompra;
import com.lacosecha.erp.service.OrdenCompraCalculos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record OrdenCompraResumenResponse(
        Long id,
        String codigoOrden,
        Long proveedorId,
        String proveedorRazonSocial,
        Long sucursalDestinoId,
        String sucursalDestinoNombre,
        Long usuarioCompradorId,
        String usuarioCompradorNombre,
        LocalDateTime fechaEmision,
        LocalDate fechaEntregaEstimada,
        LocalDateTime fechaEntregaReal,
        EstadoOrdenCompra estado,
        boolean retrasada,
        BigDecimal total,
        int totalItems
) {
    public static OrdenCompraResumenResponse fromEntity(OrdenCompra orden) {
        BigDecimal total = orden.getDetalles().stream()
                .map(d -> d.getCantidadSolicitada().multiply(d.getCostoUnitario()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new OrdenCompraResumenResponse(
                orden.getId(),
                orden.getCodigoOrden(),
                orden.getProveedor().getId(),
                orden.getProveedor().getRazonSocial(),
                orden.getSucursalDestino().getId(),
                orden.getSucursalDestino().getNombre(),
                orden.getUsuarioComprador().getId(),
                orden.getUsuarioComprador().getNombre(),
                orden.getFechaEmision(),
                orden.getFechaEntregaEstimada(),
                orden.getFechaEntregaReal(),
                orden.getEstado(),
                OrdenCompraCalculos.estaRetrasada(orden.getEstado(), orden.getFechaEntregaEstimada(), LocalDate.now()),
                total,
                orden.getDetalles().size()
        );
    }
}
