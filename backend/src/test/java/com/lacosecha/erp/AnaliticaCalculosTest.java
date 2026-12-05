package com.lacosecha.erp;

import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.service.AnaliticaCalculos;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AnaliticaCalculosTest {

    @Test
    void porcentajeManejaDivisionPorCero() {
        assertEquals(0, new BigDecimal("0.00").compareTo(AnaliticaCalculos.porcentaje(0, 0)));
        assertEquals(0, new BigDecimal("0.00").compareTo(AnaliticaCalculos.porcentaje(5, 0)));
        assertEquals(0, new BigDecimal("50.00").compareTo(AnaliticaCalculos.porcentaje(1, 2)));
        assertEquals(0, new BigDecimal("33.33").compareTo(AnaliticaCalculos.porcentaje(1, 3)));
    }

    @Test
    void porcentajeDecimalManejaNulos() {
        assertEquals(0, new BigDecimal("0.00").compareTo(
                AnaliticaCalculos.porcentaje(null, BigDecimal.TEN)));
        assertEquals(0, new BigDecimal("0.00").compareTo(
                AnaliticaCalculos.porcentaje(BigDecimal.ONE, BigDecimal.ZERO)));
    }

    @Test
    void ticketPromedioRedondeaYEvitaCero() {
        assertEquals(0, new BigDecimal("0.00").compareTo(
                AnaliticaCalculos.ticketPromedio(BigDecimal.TEN, 0)));
        assertEquals(0, new BigDecimal("3.33").compareTo(
                AnaliticaCalculos.ticketPromedio(BigDecimal.TEN, 3)));
    }

    @Test
    void margenBrutoSeCalculaSobreVentasSinIva() {
        assertEquals(0, new BigDecimal("40.00").compareTo(
                AnaliticaCalculos.margenBruto(new BigDecimal("1000"), new BigDecimal("600"))));
        assertEquals(0, new BigDecimal("0.00").compareTo(
                AnaliticaCalculos.margenBruto(BigDecimal.ZERO, new BigDecimal("600"))));
    }

    @Test
    void nivelAlertaAgotamiento() {
        assertEquals("VERDE", AnaliticaCalculos.nivelAlertaAgotamiento(new BigDecimal("4.99")));
        assertEquals("AMARILLO", AnaliticaCalculos.nivelAlertaAgotamiento(new BigDecimal("7.00")));
        assertEquals("ROJO", AnaliticaCalculos.nivelAlertaAgotamiento(new BigDecimal("12.50")));
    }

    @Test
    void validarRangoRechazaFechasInvalidas() {
        assertThrows(BusinessException.class, () -> AnaliticaCalculos.validarRango(null, LocalDate.now()));
        assertThrows(BusinessException.class, () -> AnaliticaCalculos.validarRango(
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1)));
        assertThrows(BusinessException.class, () -> AnaliticaCalculos.validarRango(
                LocalDate.of(2024, 1, 1), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void validarRangoAceptaRangoValido() {
        AnaliticaCalculos.validarRango(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
    }
}
