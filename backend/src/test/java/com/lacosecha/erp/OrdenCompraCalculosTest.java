package com.lacosecha.erp;

import com.lacosecha.erp.model.entity.DetalleOrdenCompra;
import com.lacosecha.erp.model.enums.EstadoOrdenCompra;
import com.lacosecha.erp.service.OrdenCompraCalculos;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrdenCompraCalculosTest {

    private DetalleOrdenCompra detalle(BigDecimal solicitada, BigDecimal recibida) {
        DetalleOrdenCompra detalle = new DetalleOrdenCompra();
        detalle.setCantidadSolicitada(solicitada);
        detalle.setCantidadRecibida(recibida);
        return detalle;
    }

    @Test
    void calculaCostoPromedioPonderadoCuandoNoHayStock() {
        BigDecimal resultado = OrdenCompraCalculos.costoPromedioPonderado(
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("10.000"), new BigDecimal("2000.00"));

        assertEquals(0, new BigDecimal("2000.00").compareTo(resultado));
    }

    @Test
    void calculaCostoPromedioPonderadoConStockPrevio() {
        BigDecimal resultado = OrdenCompraCalculos.costoPromedioPonderado(
                new BigDecimal("10.000"), new BigDecimal("2000.00"),
                new BigDecimal("10.000"), new BigDecimal("3000.00"));

        assertEquals(0, new BigDecimal("2500.00").compareTo(resultado));
    }

    @Test
    void redondeaElCostoPromedioADosDecimales() {
        BigDecimal resultado = OrdenCompraCalculos.costoPromedioPonderado(
                new BigDecimal("10.000"), new BigDecimal("1000.00"),
                new BigDecimal("8.000"), new BigDecimal("2000.00"));

        assertEquals(0, new BigDecimal("1444.44").compareTo(resultado));
    }

    @Test
    void determinaRecepcionParcialYCompleta() {
        List<DetalleOrdenCompra> parciales = List.of(
                detalle(new BigDecimal("20.000"), new BigDecimal("8.000")),
                detalle(new BigDecimal("5.000"), new BigDecimal("5.000"))
        );
        assertEquals(EstadoOrdenCompra.RECIBIDA_PARCIAL,
                OrdenCompraCalculos.estadoTrasRecepcion(parciales));

        List<DetalleOrdenCompra> completas = List.of(
                detalle(new BigDecimal("20.000"), new BigDecimal("20.000")),
                detalle(new BigDecimal("5.000"), new BigDecimal("6.000"))
        );
        assertEquals(EstadoOrdenCompra.RECIBIDA_COMPLETA,
                OrdenCompraCalculos.estadoTrasRecepcion(completas));
    }

    @Test
    void detectaRetrasoSoloEnEstadosAbiertos() {
        LocalDate hoy = LocalDate.of(2026, 12, 4);
        LocalDate ayer = hoy.minusDays(1);
        LocalDate manana = hoy.plusDays(1);

        assertTrue(OrdenCompraCalculos.estaRetrasada(EstadoOrdenCompra.ENVIADA, ayer, hoy));
        assertTrue(OrdenCompraCalculos.estaRetrasada(EstadoOrdenCompra.RECIBIDA_PARCIAL, ayer, hoy));
        assertTrue(OrdenCompraCalculos.estaRetrasada(EstadoOrdenCompra.RETRASADA, manana, hoy));
        assertFalse(OrdenCompraCalculos.estaRetrasada(EstadoOrdenCompra.ENVIADA, manana, hoy));
        assertFalse(OrdenCompraCalculos.estaRetrasada(EstadoOrdenCompra.RECIBIDA_COMPLETA, ayer, hoy));
        assertFalse(OrdenCompraCalculos.estaRetrasada(EstadoOrdenCompra.CANCELADA, ayer, hoy));
    }
}
