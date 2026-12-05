package com.lacosecha.erp;

import com.lacosecha.erp.service.VentaCalculos;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class VentaCalculosTest {

    @Test
    void desglosaIvaIncluidoEnElPrecio() {
        VentaCalculos.LineaCalculada linea = VentaCalculos.calcularLinea(
                new BigDecimal("2"), new BigDecimal("4500.00"), new BigDecimal("19.00"));

        assertEquals(0, new BigDecimal("7563.03").compareTo(linea.base()));
        assertEquals(0, new BigDecimal("1436.97").compareTo(linea.impuesto()));
        assertEquals(0, new BigDecimal("9000.00").compareTo(linea.total()));
        assertEquals(0, linea.total().compareTo(linea.base().add(linea.impuesto())));
    }

    @Test
    void sinImpuestoLaBaseEsElTotal() {
        VentaCalculos.LineaCalculada linea = VentaCalculos.calcularLinea(
                new BigDecimal("3"), new BigDecimal("1000.00"), BigDecimal.ZERO);

        assertEquals(0, new BigDecimal("3000.00").compareTo(linea.base()));
        assertEquals(0, BigDecimal.ZERO.compareTo(linea.impuesto()));
        assertEquals(0, new BigDecimal("3000.00").compareTo(linea.total()));
    }

    @Test
    void respetaCantidadesConDecimales() {
        VentaCalculos.LineaCalculada linea = VentaCalculos.calcularLinea(
                new BigDecimal("0.750"), new BigDecimal("8000.00"), new BigDecimal("19.00"));

        assertEquals(0, new BigDecimal("6000.00").compareTo(linea.total()));
        assertEquals(0, linea.total().compareTo(linea.base().add(linea.impuesto())));
    }

    @Test
    void generaNumeroDeFacturaConFormatoConsecutivo() {
        assertEquals("FAC-01-000001", VentaCalculos.formatearNumeroFactura(1L, 1));
        assertEquals("FAC-04-000123", VentaCalculos.formatearNumeroFactura(4L, 123));
    }

    @Test
    void calculaSiguienteSecuencialDesdeElUltimoNumero() {
        assertEquals(2, VentaCalculos.siguienteSecuencial("FAC-01-000001", 1));
        assertEquals(1, VentaCalculos.siguienteSecuencial(null, 0));
        assertEquals(5, VentaCalculos.siguienteSecuencial("FAC-02-000004", 4));
        assertEquals(8, VentaCalculos.siguienteSecuencial("FORMATO-RARO", 7));
    }

    @Test
    void calculaCuadreDeCaja() {
        VentaCalculos.Cuadre cuadre = VentaCalculos.calcularCuadre(
                new BigDecimal("50000.00"),
                new BigDecimal("9000.00"),
                new BigDecimal("12500.50"),
                new BigDecimal("58000.00"));

        assertEquals(0, new BigDecimal("59000.00").compareTo(cuadre.efectivoSistema()));
        assertEquals(0, new BigDecimal("12500.50").compareTo(cuadre.digitalSistema()));
        assertEquals(0, new BigDecimal("-1000.00").compareTo(cuadre.diferencia()));
    }

    @Test
    void sinEfectivoDeclaradoNoHayDiferencia() {
        VentaCalculos.Cuadre cuadre = VentaCalculos.calcularCuadre(
                new BigDecimal("10000.00"), BigDecimal.ZERO, BigDecimal.ZERO, null);

        assertNull(cuadre.diferencia());
        assertEquals(0, new BigDecimal("10000.00").compareTo(cuadre.efectivoSistema()));
    }
}
