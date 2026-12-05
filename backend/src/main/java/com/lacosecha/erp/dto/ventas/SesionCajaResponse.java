package com.lacosecha.erp.dto.ventas;

import com.lacosecha.erp.model.entity.SesionCaja;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SesionCajaResponse(
        Long id,
        String numeroCaja,
        Long sucursalId,
        String sucursalNombre,
        Long cajeroId,
        String cajeroNombre,
        LocalDateTime fechaApertura,
        LocalDateTime fechaCierre,
        BigDecimal montoInicial,
        BigDecimal efectivoSistema,
        BigDecimal efectivoDeclarado,
        BigDecimal digitalSistema,
        BigDecimal diferencia,
        String estado,
        long cantidadVentas,
        BigDecimal totalVentas
) {
    public static SesionCajaResponse fromEntity(SesionCaja sesion, long cantidadVentas, BigDecimal totalVentas) {
        BigDecimal diferencia = sesion.getEfectivoDeclarado() == null
                ? null
                : sesion.getEfectivoDeclarado().subtract(sesion.getEfectivoSistema());
        String estado = sesion.getFechaCierre() == null ? "ABIERTA" : "CERRADA";
        return new SesionCajaResponse(
                sesion.getId(),
                sesion.getNumeroCaja(),
                sesion.getSucursal().getId(),
                sesion.getSucursal().getNombre(),
                sesion.getUsuarioCajero().getId(),
                sesion.getUsuarioCajero().getNombre(),
                sesion.getFechaApertura(),
                sesion.getFechaCierre(),
                sesion.getMontoInicial(),
                sesion.getEfectivoSistema(),
                sesion.getEfectivoDeclarado(),
                sesion.getDigitalSistema(),
                diferencia,
                estado,
                cantidadVentas,
                totalVentas == null ? BigDecimal.ZERO : totalVentas
        );
    }
}
