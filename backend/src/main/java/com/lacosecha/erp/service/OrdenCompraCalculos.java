package com.lacosecha.erp.service;

import com.lacosecha.erp.model.entity.DetalleOrdenCompra;
import com.lacosecha.erp.model.enums.EstadoOrdenCompra;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Cálculos puros del ciclo de órdenes de compra.
 */
public final class OrdenCompraCalculos {

    private OrdenCompraCalculos() {
    }

    public static BigDecimal costoPromedioPonderado(BigDecimal stockActual,
                                                    BigDecimal costoActual,
                                                    BigDecimal cantidadRecibida,
                                                    BigDecimal costoUnitario) {
        BigDecimal cantidad = cantidadRecibida != null ? cantidadRecibida : BigDecimal.ZERO;
        if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            return costoActual != null
                    ? costoActual.setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal stock = stockActual != null ? stockActual : BigDecimal.ZERO;
        BigDecimal costo = costoActual != null ? costoActual : BigDecimal.ZERO;
        BigDecimal nuevoStock = stock.add(cantidad);

        if (nuevoStock.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal unitario = costoUnitario != null ? costoUnitario : BigDecimal.ZERO;
            return unitario.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal valorActual = stock.multiply(costo);
        BigDecimal valorEntrada = cantidad.multiply(costoUnitario != null ? costoUnitario : BigDecimal.ZERO);

        return valorActual.add(valorEntrada).divide(nuevoStock, 2, RoundingMode.HALF_UP);
    }

    public static EstadoOrdenCompra estadoTrasRecepcion(List<DetalleOrdenCompra> detalles) {
        boolean completa = detalles.stream()
                .allMatch(detalle -> detalle.getCantidadRecibida()
                        .compareTo(detalle.getCantidadSolicitada()) >= 0);

        return completa ? EstadoOrdenCompra.RECIBIDA_COMPLETA : EstadoOrdenCompra.RECIBIDA_PARCIAL;
    }

    public static boolean estaRetrasada(EstadoOrdenCompra estado,
                                        LocalDate fechaEntregaEstimada,
                                        LocalDate hoy) {
        if (estado == EstadoOrdenCompra.RETRASADA) {
            return true;
        }
        if (estado != EstadoOrdenCompra.ENVIADA && estado != EstadoOrdenCompra.RECIBIDA_PARCIAL) {
            return false;
        }
        return fechaEntregaEstimada != null && fechaEntregaEstimada.isBefore(hoy);
    }
}
