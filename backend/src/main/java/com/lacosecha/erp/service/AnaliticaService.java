package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.analitica.AnaliticaFiltros;
import com.lacosecha.erp.dto.analitica.DashboardResponse;
import com.lacosecha.erp.dto.analitica.KpiAgotamientoResponse;
import com.lacosecha.erp.dto.analitica.KpiBajaRotacionResponse;
import com.lacosecha.erp.dto.analitica.KpiMargenResponse;
import com.lacosecha.erp.dto.analitica.KpiProveedoresResponse;
import com.lacosecha.erp.dto.analitica.KpiTicketPromedioResponse;
import com.lacosecha.erp.dto.analitica.KpiVentasResponse;
import com.lacosecha.erp.repository.AnaliticaQueryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AnaliticaService {

    private static final int DIAS_INACTIVIDAD_DEFAULT = 30;
    private static final int DIAS_INACTIVIDAD_MIN = 1;
    private static final int DIAS_INACTIVIDAD_MAX = 365;

    private final AnaliticaQueryRepository repository;

    public AnaliticaService(AnaliticaQueryRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(LocalDate desde,
                                      LocalDate hasta,
                                      Long sucursalId,
                                      Long categoriaId,
                                      Long proveedorId,
                                      Integer diasInactividad) {
        AnaliticaFiltros filtros = resolverFiltros(desde, hasta, sucursalId, categoriaId, proveedorId, diasInactividad);
        AnaliticaCalculos.validarRango(filtros.desde(), filtros.hasta());

        return new DashboardResponse(
                filtros,
                LocalDateTime.now(),
                construirVentas(filtros),
                construirTicketPromedio(filtros),
                construirAgotamiento(filtros),
                construirBajaRotacion(filtros),
                construirMargen(filtros),
                construirProveedores(filtros));
    }

    private AnaliticaFiltros resolverFiltros(LocalDate desde,
                                             LocalDate hasta,
                                             Long sucursalId,
                                             Long categoriaId,
                                             Long proveedorId,
                                             Integer diasInactividad) {
        LocalDate hastaFinal = hasta != null ? hasta : LocalDate.now();
        LocalDate desdeFinal = desde != null ? desde : hastaFinal.withDayOfMonth(1);
        int dias = diasInactividad != null ? diasInactividad : DIAS_INACTIVIDAD_DEFAULT;
        dias = Math.max(DIAS_INACTIVIDAD_MIN, Math.min(DIAS_INACTIVIDAD_MAX, dias));
        return new AnaliticaFiltros(desdeFinal, hastaFinal, sucursalId, categoriaId, proveedorId, dias);
    }

    private KpiVentasResponse construirVentas(AnaliticaFiltros filtros) {
        AnaliticaQueryRepository.VentasTotalesRow totales = repository.totalesVentas(filtros);
        List<KpiVentasResponse.VentaPorSucursal> porSucursal = repository.ventasPorSucursal(filtros).stream()
                .map(row -> new KpiVentasResponse.VentaPorSucursal(
                        row.sucursalId(),
                        row.nombre(),
                        AnaliticaCalculos.redondear(row.total()),
                        row.facturas()))
                .toList();
        BigDecimal total = totales == null ? BigDecimal.ZERO : AnaliticaCalculos.redondear(totales.ventas());
        long facturas = totales == null ? 0 : totales.facturas();
        return new KpiVentasResponse(total, facturas, porSucursal);
    }

    private KpiTicketPromedioResponse construirTicketPromedio(AnaliticaFiltros filtros) {
        List<KpiTicketPromedioResponse.PuntoTendencia> tendencia = new ArrayList<>();
        for (AnaliticaQueryRepository.TendenciaRow row : repository.tendenciaDiaria(filtros)) {
            BigDecimal total = AnaliticaCalculos.redondear(row.total());
            tendencia.add(new KpiTicketPromedioResponse.PuntoTendencia(
                    row.fecha(),
                    total,
                    row.facturas(),
                    AnaliticaCalculos.ticketPromedio(total, row.facturas())));
        }
        BigDecimal totalGlobal = tendencia.stream()
                .map(KpiTicketPromedioResponse.PuntoTendencia::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long facturasGlobal = tendencia.stream()
                .mapToLong(KpiTicketPromedioResponse.PuntoTendencia::facturas)
                .sum();
        return new KpiTicketPromedioResponse(
                AnaliticaCalculos.ticketPromedio(totalGlobal, facturasGlobal),
                tendencia);
    }

    private KpiAgotamientoResponse construirAgotamiento(AnaliticaFiltros filtros) {
        AnaliticaQueryRepository.AgotamientoResumenRow resumen = repository.resumenAgotamiento(filtros);
        long total = resumen == null ? 0 : resumen.total();
        long riesgo = resumen == null ? 0 : resumen.riesgo();
        BigDecimal porcentaje = AnaliticaCalculos.porcentaje(riesgo, total);
        List<KpiAgotamientoResponse.ProductoRiesgo> top = repository.topRiesgo(filtros).stream()
                .map(row -> new KpiAgotamientoResponse.ProductoRiesgo(
                        row.sucursalId(),
                        row.sucursal(),
                        row.productoId(),
                        row.producto(),
                        row.categoria(),
                        AnaliticaCalculos.redondear(row.stockActual()),
                        AnaliticaCalculos.redondear(row.stockMinimo()),
                        AnaliticaCalculos.redondear(row.faltante())))
                .toList();
        return new KpiAgotamientoResponse(
                porcentaje,
                AnaliticaCalculos.nivelAlertaAgotamiento(porcentaje),
                total,
                riesgo,
                top);
    }

    private KpiBajaRotacionResponse construirBajaRotacion(AnaliticaFiltros filtros) {
        AnaliticaQueryRepository.BajaRotacionResumenRow resumen = repository.resumenBajaRotacion(filtros);
        BigDecimal capital = resumen == null ? BigDecimal.ZERO : AnaliticaCalculos.redondear(resumen.capital());
        long productos = resumen == null ? 0 : resumen.productos();

        List<KpiBajaRotacionResponse.CategoriaInmovilizada> porCategoria =
                repository.bajaRotacionPorCategoria(filtros).stream()
                        .map(row -> new KpiBajaRotacionResponse.CategoriaInmovilizada(
                                row.categoria(),
                                AnaliticaCalculos.redondear(row.capital()),
                                row.productos()))
                        .sorted(Comparator.comparing(KpiBajaRotacionResponse.CategoriaInmovilizada::capital))
                        .toList();

        List<KpiBajaRotacionResponse.ProductoInmovilizado> detalle =
                repository.detalleBajaRotacion(filtros).stream()
                        .map(row -> new KpiBajaRotacionResponse.ProductoInmovilizado(
                                row.sucursalId(),
                                row.sucursal(),
                                row.productoId(),
                                row.producto(),
                                row.categoria(),
                                AnaliticaCalculos.redondear(row.stockActual()),
                                AnaliticaCalculos.redondear(row.costoPromedio()),
                                AnaliticaCalculos.redondear(row.capital()),
                                row.fechaUltimaVenta()))
                        .toList();

        return new KpiBajaRotacionResponse(
                capital,
                productos,
                filtros.diasInactividad(),
                porCategoria,
                detalle);
    }

    private KpiMargenResponse construirMargen(AnaliticaFiltros filtros) {
        List<KpiMargenResponse.MargenCategoria> porCategoria = repository.margenPorCategoria(filtros).stream()
                .map(row -> {
                    BigDecimal ventas = AnaliticaCalculos.redondear(row.ventas());
                    BigDecimal costo = AnaliticaCalculos.redondear(row.costo());
                    return new KpiMargenResponse.MargenCategoria(
                            row.categoria(),
                            ventas,
                            costo,
                            AnaliticaCalculos.margenBruto(ventas, costo));
                })
                .toList();

        BigDecimal ventasBase = porCategoria.stream()
                .map(KpiMargenResponse.MargenCategoria::ventas)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costoVentas = porCategoria.stream()
                .map(KpiMargenResponse.MargenCategoria::costo)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new KpiMargenResponse(
                AnaliticaCalculos.redondear(ventasBase),
                AnaliticaCalculos.redondear(costoVentas),
                AnaliticaCalculos.margenBruto(ventasBase, costoVentas),
                porCategoria);
    }

    private KpiProveedoresResponse construirProveedores(AnaliticaFiltros filtros) {
        List<AnaliticaQueryRepository.CumplimientoProveedorRow> filas = repository.cumplimientoPorProveedor(filtros);

        List<KpiProveedoresResponse.ProveedorCumplimiento> porProveedor = filas.stream()
                .map(row -> new KpiProveedoresResponse.ProveedorCumplimiento(
                        row.proveedorId(),
                        row.razonSocial(),
                        row.recibidas(),
                        row.aTiempo(),
                        AnaliticaCalculos.porcentaje(row.aTiempo(), row.recibidas())))
                .sorted(Comparator.comparing(KpiProveedoresResponse.ProveedorCumplimiento::cumplimiento))
                .toList();

        long recibidas = filas.stream().mapToLong(AnaliticaQueryRepository.CumplimientoProveedorRow::recibidas).sum();
        long aTiempo = filas.stream().mapToLong(AnaliticaQueryRepository.CumplimientoProveedorRow::aTiempo).sum();

        return new KpiProveedoresResponse(
                AnaliticaCalculos.porcentaje(aTiempo, recibidas),
                recibidas,
                aTiempo,
                porProveedor);
    }
}
