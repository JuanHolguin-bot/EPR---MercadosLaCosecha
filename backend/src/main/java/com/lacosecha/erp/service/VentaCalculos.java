package com.lacosecha.erp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Cálculos puros del módulo de ventas. Los precios de venta ya incluyen IVA,
 * por lo que la base y el impuesto se desglosan hacia atrás.
 */
public final class VentaCalculos {

    private static final int ESCALA = 2;
    private static final RoundingMode REDONDEO = RoundingMode.HALF_UP;

    private VentaCalculos() {
    }

    public record LineaCalculada(BigDecimal base, BigDecimal impuesto, BigDecimal total) {
    }

    public record Cuadre(BigDecimal efectivoSistema, BigDecimal digitalSistema, BigDecimal diferencia) {
    }

    public static BigDecimal redondear(BigDecimal valor) {
        return valor.setScale(ESCALA, REDONDEO);
    }

    public static LineaCalculada calcularLinea(BigDecimal cantidad,
                                               BigDecimal precioUnitario,
                                               BigDecimal porcentajeImpuesto) {
        BigDecimal total = redondear(cantidad.multiply(precioUnitario));
        BigDecimal porcentaje = porcentajeImpuesto != null ? porcentajeImpuesto : BigDecimal.ZERO;

        if (porcentaje.compareTo(BigDecimal.ZERO) <= 0) {
            return new LineaCalculada(total, BigDecimal.ZERO.setScale(ESCALA), total);
        }

        BigDecimal factor = BigDecimal.ONE.add(
                porcentaje.divide(BigDecimal.valueOf(100), 6, REDONDEO));
        BigDecimal base = total.divide(factor, ESCALA, REDONDEO);
        BigDecimal impuesto = total.subtract(base).setScale(ESCALA, REDONDEO);
        return new LineaCalculada(base, impuesto, total);
    }

    /**
     * Número de factura consecutivo por sucursal, con el formato FAC-01-000001.
     */
    public static String formatearNumeroFactura(Long sucursalId, long secuencial) {
        return "FAC-%02d-%06d".formatted(sucursalId, secuencial);
    }

    /**
     * Calcula el siguiente consecutivo a partir del último número emitido.
     * Si el último número no se puede interpretar, cae al total de ventas + 1.
     */
    public static int siguienteSecuencial(String ultimoNumeroFactura, long ventasExistentes) {
        if (ultimoNumeroFactura != null) {
            int separador = ultimoNumeroFactura.lastIndexOf('-');
            if (separador >= 0 && separador < ultimoNumeroFactura.length() - 1) {
                try {
                    return Integer.parseInt(ultimoNumeroFactura.substring(separador + 1)) + 1;
                } catch (NumberFormatException ignored) {
                    // Formato inesperado: se usa el conteo como respaldo.
                }
            }
        }
        return (int) ventasExistentes + 1;
    }

    public static Cuadre calcularCuadre(BigDecimal montoInicial,
                                        BigDecimal efectivoPagos,
                                        BigDecimal digitalPagos,
                                        BigDecimal efectivoDeclarado) {
        BigDecimal efectivoSistema = redondear(montoInicial.add(efectivoPagos));
        BigDecimal digitalSistema = redondear(digitalPagos);
        BigDecimal diferencia = efectivoDeclarado == null
                ? null
                : redondear(efectivoDeclarado.subtract(efectivoSistema));
        return new Cuadre(efectivoSistema, digitalSistema, diferencia);
    }
}
