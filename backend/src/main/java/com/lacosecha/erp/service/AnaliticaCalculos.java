package com.lacosecha.erp.service;

import com.lacosecha.erp.exception.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Cálculos puros del dashboard analítico (KPI cards y clasificaciones).
 */
public final class AnaliticaCalculos {

    private static final int ESCALA = 2;
    private static final int ESCALA_PORCENTAJE = 2;
    private static final RoundingMode REDONDEO = RoundingMode.HALF_UP;
    private static final int RANGO_MAXIMO_DIAS = 730;

    private AnaliticaCalculos() {
    }

    public static BigDecimal redondear(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(ESCALA, REDONDEO);
    }

    public static BigDecimal porcentaje(long numerador, long denominador) {
        if (denominador <= 0) {
            return BigDecimal.ZERO.setScale(ESCALA_PORCENTAJE);
        }
        return BigDecimal.valueOf(numerador)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominador), ESCALA_PORCENTAJE, REDONDEO);
    }

    public static BigDecimal porcentaje(BigDecimal numerador, BigDecimal denominador) {
        if (denominador == null || denominador.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(ESCALA_PORCENTAJE);
        }
        BigDecimal n = numerador == null ? BigDecimal.ZERO : numerador;
        return n.multiply(BigDecimal.valueOf(100))
                .divide(denominador, ESCALA_PORCENTAJE, REDONDEO);
    }

    public static BigDecimal ticketPromedio(BigDecimal total, long facturas) {
        if (facturas <= 0) {
            return BigDecimal.ZERO.setScale(ESCALA);
        }
        BigDecimal t = total == null ? BigDecimal.ZERO : total;
        return t.divide(BigDecimal.valueOf(facturas), ESCALA, REDONDEO);
    }

    /**
     * Margen bruto sobre ventas sin IVA: ((ventas - costo) / ventas) * 100.
     */
    public static BigDecimal margenBruto(BigDecimal ventasBase, BigDecimal costoVentas) {
        if (ventasBase == null || ventasBase.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(ESCALA_PORCENTAJE);
        }
        BigDecimal costo = costoVentas == null ? BigDecimal.ZERO : costoVentas;
        return ventasBase.subtract(costo)
                .multiply(BigDecimal.valueOf(100))
                .divide(ventasBase, ESCALA_PORCENTAJE, REDONDEO);
    }

    public static String nivelAlertaAgotamiento(BigDecimal porcentaje) {
        BigDecimal valor = porcentaje == null ? BigDecimal.ZERO : porcentaje;
        if (valor.compareTo(BigDecimal.valueOf(10)) > 0) {
            return "ROJO";
        }
        if (valor.compareTo(BigDecimal.valueOf(5)) > 0) {
            return "AMARILLO";
        }
        return "VERDE";
    }

    public static void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new BusinessException("Las fechas desde y hasta son obligatorias");
        }
        if (desde.isAfter(hasta)) {
            throw new BusinessException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) > RANGO_MAXIMO_DIAS) {
            throw new BusinessException("El rango de fechas no puede superar los 730 días");
        }
    }
}
