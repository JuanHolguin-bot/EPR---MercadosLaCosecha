package com.lacosecha.erp.dto.abastecimiento;

import com.lacosecha.erp.model.entity.DetalleOrdenCompra;
import com.lacosecha.erp.model.entity.OrdenCompra;
import com.lacosecha.erp.model.enums.EstadoOrdenCompra;
import com.lacosecha.erp.service.OrdenCompraCalculos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record OrdenCompraResponse(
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
        String observacionesRecepcion,
        BigDecimal total,
        List<DetalleOrdenCompraResponse> detalles
) {
    public record DetalleOrdenCompraResponse(
            Long id,
            Long productoId,
            String productoNombre,
            String unidadMedida,
            BigDecimal cantidadSolicitada,
            BigDecimal cantidadRecibida,
            BigDecimal cantidadPendiente,
            BigDecimal costoUnitario,
            BigDecimal subtotal
    ) {
        public static DetalleOrdenCompraResponse fromEntity(DetalleOrdenCompra detalle) {
            BigDecimal pendiente = detalle.getCantidadSolicitada()
                    .subtract(detalle.getCantidadRecibida())
                    .max(BigDecimal.ZERO);

            BigDecimal subtotal = detalle.getCantidadSolicitada()
                    .multiply(detalle.getCostoUnitario())
                    .setScale(2, RoundingMode.HALF_UP);

            return new DetalleOrdenCompraResponse(
                    detalle.getId(),
                    detalle.getProducto().getId(),
                    detalle.getProducto().getNombre(),
                    detalle.getProducto().getUnidadMedida(),
                    detalle.getCantidadSolicitada(),
                    detalle.getCantidadRecibida(),
                    pendiente,
                    detalle.getCostoUnitario(),
                    subtotal
            );
        }
    }

    public static OrdenCompraResponse fromEntity(OrdenCompra orden) {
        BigDecimal total = orden.getDetalles().stream()
                .map(d -> d.getCantidadSolicitada().multiply(d.getCostoUnitario()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        return new OrdenCompraResponse(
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
                orden.getObservacionesRecepcion(),
                total,
                orden.getDetalles().stream().map(DetalleOrdenCompraResponse::fromEntity).toList()
        );
    }
}
