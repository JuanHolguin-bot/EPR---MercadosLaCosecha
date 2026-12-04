package com.lacosecha.erp.dto.inventario;

import com.lacosecha.erp.model.entity.DetalleTraslado;
import com.lacosecha.erp.model.entity.TrasladoSucursal;
import com.lacosecha.erp.model.enums.EstadoTraslado;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record TrasladoResponse(
        Long id,
        Long sucursalOrigenId,
        String sucursalOrigenNombre,
        Long sucursalDestinoId,
        String sucursalDestinoNombre,
        Long usuarioSolicitaId,
        String usuarioSolicitaNombre,
        Long usuarioAutorizaId,
        String usuarioAutorizaNombre,
        LocalDateTime fechaSolicitud,
        LocalDateTime fechaRecepcion,
        EstadoTraslado estado,
        List<DetalleTrasladoResponse> detalles
) {
    public record DetalleTrasladoResponse(
            Long id,
            Long productoId,
            String productoNombre,
            String unidadMedida,
            BigDecimal cantidadSolicitada,
            BigDecimal cantidadRecibida
    ) {
        public static DetalleTrasladoResponse fromEntity(DetalleTraslado d) {
            return new DetalleTrasladoResponse(
                    d.getId(),
                    d.getProducto().getId(),
                    d.getProducto().getNombre(),
                    d.getProducto().getUnidadMedida(),
                    d.getCantidadSolicitada(),
                    d.getCantidadRecibida()
            );
        }
    }

    public static TrasladoResponse fromEntity(TrasladoSucursal t) {
        return new TrasladoResponse(
                t.getId(),
                t.getSucursalOrigen().getId(),
                t.getSucursalOrigen().getNombre(),
                t.getSucursalDestino().getId(),
                t.getSucursalDestino().getNombre(),
                t.getUsuarioSolicita().getId(),
                t.getUsuarioSolicita().getNombre(),
                t.getUsuarioAutoriza() != null ? t.getUsuarioAutoriza().getId() : null,
                t.getUsuarioAutoriza() != null ? t.getUsuarioAutoriza().getNombre() : null,
                t.getFechaSolicitud(),
                t.getFechaRecepcion(),
                t.getEstado(),
                t.getDetalles().stream().map(DetalleTrasladoResponse::fromEntity).toList()
        );
    }
}
