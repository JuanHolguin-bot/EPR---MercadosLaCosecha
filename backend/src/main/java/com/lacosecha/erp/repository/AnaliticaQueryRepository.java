package com.lacosecha.erp.repository;

import com.lacosecha.erp.dto.analitica.AnaliticaFiltros;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Consultas de solo lectura para el dashboard analítico.
 *
 * Se usa JDBC con SQL estándar (compatible con PostgreSQL y H2 en modo
 * PostgreSQL) porque los KPIs requieren agregaciones y JOINs que en JPQL
 * quedarían poco legibles. Los filtros se agregan dinámicamente para no
 * enviar parámetros nulos a PostgreSQL.
 */
@Repository
public class AnaliticaQueryRepository {

    private static final int LIMITE_TOP_RIESGO = 10;
    private static final int LIMITE_DETALLE_INMOVILIZADO = 20;

    private final NamedParameterJdbcTemplate jdbc;

    public AnaliticaQueryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------
    // KPI 1 y 2: ventas, sucursales y tendencia
    // ------------------------------------------------------------------

    public VentasTotalesRow totalesVentas(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = paramsVentas(filtros);
        String sql = "WITH lineas AS (" + lineasSql(filtros) + ") "
                + "SELECT COALESCE(SUM(venta_base), 0) AS ventas, "
                + "COUNT(DISTINCT venta_id) AS facturas FROM lineas";
        return jdbc.queryForObject(sql, params, (rs, rowNum) ->
                new VentasTotalesRow(rs.getBigDecimal("ventas"), rs.getLong("facturas")));
    }

    public List<VentaSucursalRow> ventasPorSucursal(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = paramsVentas(filtros);
        StringBuilder sql = new StringBuilder("WITH lineas AS (").append(lineasSql(filtros)).append(") ")
                .append("SELECT s.id AS sucursal_id, s.nombre AS sucursal, ")
                .append("COALESCE(SUM(l.venta_base), 0) AS total, ")
                .append("COUNT(DISTINCT l.venta_id) AS facturas ")
                .append("FROM sucursal s LEFT JOIN lineas l ON l.sucursal_id = s.id ");
        if (filtros.sucursalId() != null) {
            sql.append("WHERE s.id = :sucursalId ");
        }
        sql.append("GROUP BY s.id, s.nombre ORDER BY s.id");
        return jdbc.query(sql.toString(), params, (rs, rowNum) -> new VentaSucursalRow(
                rs.getLong("sucursal_id"),
                rs.getString("sucursal"),
                rs.getBigDecimal("total"),
                rs.getLong("facturas")));
    }

    public List<TendenciaRow> tendenciaDiaria(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = paramsVentas(filtros);
        String sql = "WITH lineas AS (" + lineasSql(filtros) + ") "
                + "SELECT CAST(fecha_hora AS DATE) AS fecha, "
                + "COALESCE(SUM(venta_base), 0) AS total, "
                + "COUNT(DISTINCT venta_id) AS facturas "
                + "FROM lineas GROUP BY CAST(fecha_hora AS DATE) ORDER BY fecha";
        return jdbc.query(sql, params, (rs, rowNum) -> new TendenciaRow(
                rs.getObject("fecha", LocalDate.class),
                rs.getBigDecimal("total"),
                rs.getLong("facturas")));
    }

    // ------------------------------------------------------------------
    // KPI 3: agotamiento / riesgo de stockout
    // ------------------------------------------------------------------

    public AgotamientoResumenRow resumenAgotamiento(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(*) AS total, "
                        + "COALESCE(SUM(CASE WHEN i.stock_actual <= i.stock_minimo THEN 1 ELSE 0 END), 0) AS riesgo "
                        + "FROM inventario_sucursal i JOIN producto p ON p.id = i.producto_id WHERE 1 = 1 ");
        agregarFiltrosInventario(sql, params, filtros);
        return jdbc.queryForObject(sql.toString(), params, (rs, rowNum) ->
                new AgotamientoResumenRow(rs.getLong("total"), rs.getLong("riesgo")));
    }

    public List<RiesgoRow> topRiesgo(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder(
                "SELECT s.id AS sucursal_id, s.nombre AS sucursal, p.id AS producto_id, "
                        + "p.nombre AS producto, c.nombre AS categoria, "
                        + "i.stock_actual, i.stock_minimo, "
                        + "CASE WHEN i.stock_actual < i.stock_minimo "
                        + "THEN i.stock_minimo - i.stock_actual ELSE 0 END AS faltante "
                        + "FROM inventario_sucursal i "
                        + "JOIN sucursal s ON s.id = i.sucursal_id "
                        + "JOIN producto p ON p.id = i.producto_id "
                        + "JOIN categoria c ON c.id = p.categoria_id "
                        + "WHERE i.stock_actual <= i.stock_minimo ");
        agregarFiltrosInventario(sql, params, filtros);
        sql.append("ORDER BY CASE WHEN i.stock_actual <= 0 THEN 0 ELSE 1 END, ")
                .append("CASE WHEN s.nombre IN ('Sucursal Centro', 'Sucursal Belén') THEN 0 ELSE 1 END, ")
                .append("CASE WHEN i.stock_minimo > 0 THEN i.stock_actual / i.stock_minimo ELSE 0 END ASC, ")
                .append("i.stock_actual ASC LIMIT ").append(LIMITE_TOP_RIESGO);
        return jdbc.query(sql.toString(), params, (rs, rowNum) -> new RiesgoRow(
                rs.getLong("sucursal_id"),
                rs.getString("sucursal"),
                rs.getLong("producto_id"),
                rs.getString("producto"),
                rs.getString("categoria"),
                rs.getBigDecimal("stock_actual"),
                rs.getBigDecimal("stock_minimo"),
                rs.getBigDecimal("faltante")));
    }

    // ------------------------------------------------------------------
    // KPI 4: baja rotación / inventario inmovilizado
    // ------------------------------------------------------------------

    public BajaRotacionResumenRow resumenBajaRotacion(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(i.stock_actual * i.costo_promedio), 0) AS capital, "
                        + "COUNT(*) AS productos "
                        + "FROM inventario_sucursal i JOIN producto p ON p.id = i.producto_id "
                        + "WHERE i.stock_actual > 0 AND " + condicionInactividad() + " ");
        params.addValue("fechaCorte", fechaCorteInactividad(filtros.diasInactividad()));
        agregarFiltrosInventario(sql, params, filtros);
        return jdbc.queryForObject(sql.toString(), params, (rs, rowNum) ->
                new BajaRotacionResumenRow(rs.getBigDecimal("capital"), rs.getLong("productos")));
    }

    public List<BajaRotacionCategoriaRow> bajaRotacionPorCategoria(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder(
                "SELECT c.nombre AS categoria, "
                        + "COALESCE(SUM(i.stock_actual * i.costo_promedio), 0) AS capital, "
                        + "COUNT(*) AS productos "
                        + "FROM inventario_sucursal i "
                        + "JOIN producto p ON p.id = i.producto_id "
                        + "JOIN categoria c ON c.id = p.categoria_id "
                        + "WHERE i.stock_actual > 0 AND " + condicionInactividad() + " ");
        params.addValue("fechaCorte", fechaCorteInactividad(filtros.diasInactividad()));
        agregarFiltrosInventario(sql, params, filtros);
        sql.append("GROUP BY c.id, c.nombre ORDER BY capital ASC");
        return jdbc.query(sql.toString(), params, (rs, rowNum) -> new BajaRotacionCategoriaRow(
                rs.getString("categoria"),
                rs.getBigDecimal("capital"),
                rs.getLong("productos")));
    }

    public List<BajaRotacionDetalleRow> detalleBajaRotacion(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder(
                "SELECT s.id AS sucursal_id, s.nombre AS sucursal, p.id AS producto_id, "
                        + "p.nombre AS producto, c.nombre AS categoria, "
                        + "i.stock_actual, i.costo_promedio, "
                        + "(i.stock_actual * i.costo_promedio) AS capital, i.fecha_ultima_venta "
                        + "FROM inventario_sucursal i "
                        + "JOIN sucursal s ON s.id = i.sucursal_id "
                        + "JOIN producto p ON p.id = i.producto_id "
                        + "JOIN categoria c ON c.id = p.categoria_id "
                        + "WHERE i.stock_actual > 0 AND " + condicionInactividad() + " ");
        params.addValue("fechaCorte", fechaCorteInactividad(filtros.diasInactividad()));
        agregarFiltrosInventario(sql, params, filtros);
        sql.append("ORDER BY capital DESC LIMIT ").append(LIMITE_DETALLE_INMOVILIZADO);
        return jdbc.query(sql.toString(), params, (rs, rowNum) -> {
            Timestamp ultima = rs.getTimestamp("fecha_ultima_venta");
            return new BajaRotacionDetalleRow(
                    rs.getLong("sucursal_id"),
                    rs.getString("sucursal"),
                    rs.getLong("producto_id"),
                    rs.getString("producto"),
                    rs.getString("categoria"),
                    rs.getBigDecimal("stock_actual"),
                    rs.getBigDecimal("costo_promedio"),
                    rs.getBigDecimal("capital"),
                    ultima == null ? null : ultima.toLocalDateTime().toLocalDate());
        });
    }

    // ------------------------------------------------------------------
    // KPI 5: margen bruto por categoría
    // ------------------------------------------------------------------

    public List<MargenCategoriaRow> margenPorCategoria(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = paramsVentas(filtros);
        String sql = "WITH lineas AS (" + lineasSql(filtros) + ") "
                + "SELECT c.nombre AS categoria, "
                + "COALESCE(SUM(l.venta_base), 0) AS ventas, "
                + "COALESCE(SUM(l.cantidad * COALESCE(inv.costo_promedio, 0)), 0) AS costo "
                + "FROM lineas l "
                + "JOIN categoria c ON c.id = l.categoria_id "
                + "LEFT JOIN inventario_sucursal inv ON inv.sucursal_id = l.sucursal_id "
                + "AND inv.producto_id = l.producto_id "
                + "GROUP BY c.id, c.nombre ORDER BY c.nombre";
        return jdbc.query(sql, params, (rs, rowNum) -> new MargenCategoriaRow(
                rs.getString("categoria"),
                rs.getBigDecimal("ventas"),
                rs.getBigDecimal("costo")));
    }

    // ------------------------------------------------------------------
    // KPI 6: cumplimiento de proveedores
    // ------------------------------------------------------------------

    public List<CumplimientoProveedorRow> cumplimientoPorProveedor(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("desde", filtros.desde().atStartOfDay());
        params.addValue("hasta", filtros.hasta().plusDays(1).atStartOfDay());

        StringBuilder sql = new StringBuilder(
                "SELECT pr.id AS proveedor_id, pr.razon_social, "
                        + "COUNT(*) AS recibidas, "
                        + "COALESCE(SUM(CASE WHEN o.estado = 'RECIBIDA_COMPLETA' "
                        + "AND CAST(o.fecha_entrega_real AS DATE) <= o.fecha_entrega_estimada "
                        + "THEN 1 ELSE 0 END), 0) AS a_tiempo "
                        + "FROM orden_compra o "
                        + "JOIN proveedor pr ON pr.id = o.proveedor_id "
                        + "WHERE o.fecha_entrega_real IS NOT NULL "
                        + "AND o.estado IN ('RECIBIDA_COMPLETA', 'RECIBIDA_PARCIAL') "
                        + "AND o.fecha_emision >= :desde AND o.fecha_emision < :hasta ");
        if (filtros.sucursalId() != null) {
            sql.append("AND o.sucursal_destino_id = :sucursalId ");
            params.addValue("sucursalId", filtros.sucursalId());
        }
        if (filtros.proveedorId() != null) {
            sql.append("AND o.proveedor_id = :proveedorId ");
            params.addValue("proveedorId", filtros.proveedorId());
        }
        if (filtros.categoriaId() != null) {
            sql.append("AND EXISTS (SELECT 1 FROM detalle_orden_compra doc "
                    + "JOIN producto prod ON prod.id = doc.producto_id "
                    + "WHERE doc.orden_compra_id = o.id AND prod.categoria_id = :categoriaId) ");
            params.addValue("categoriaId", filtros.categoriaId());
        }
        sql.append("GROUP BY pr.id, pr.razon_social");
        return jdbc.query(sql.toString(), params, (rs, rowNum) -> new CumplimientoProveedorRow(
                rs.getLong("proveedor_id"),
                rs.getString("razon_social"),
                rs.getLong("recibidas"),
                rs.getLong("a_tiempo")));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String lineasSql(AnaliticaFiltros filtros) {
        StringBuilder sql = new StringBuilder(
                "SELECT v.id AS venta_id, v.sucursal_id, v.fecha_hora, "
                        + "dv.cantidad, dv.subtotal, dv.porcentaje_impuesto, dv.producto_id, "
                        + "(dv.subtotal / (1 + dv.porcentaje_impuesto / 100.0)) AS venta_base, "
                        + "p.categoria_id "
                        + "FROM venta v "
                        + "JOIN detalle_venta dv ON dv.venta_id = v.id "
                        + "JOIN producto p ON p.id = dv.producto_id "
                        + "WHERE v.fecha_hora >= :desde AND v.fecha_hora < :hasta ");
        if (filtros.sucursalId() != null) {
            sql.append("AND v.sucursal_id = :sucursalId ");
        }
        if (filtros.categoriaId() != null) {
            sql.append("AND p.categoria_id = :categoriaId ");
        }
        return sql.toString();
    }

    private MapSqlParameterSource paramsVentas(AnaliticaFiltros filtros) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("desde", filtros.desde().atStartOfDay());
        params.addValue("hasta", filtros.hasta().plusDays(1).atStartOfDay());
        if (filtros.sucursalId() != null) {
            params.addValue("sucursalId", filtros.sucursalId());
        }
        if (filtros.categoriaId() != null) {
            params.addValue("categoriaId", filtros.categoriaId());
        }
        return params;
    }

    private void agregarFiltrosInventario(StringBuilder sql,
                                          MapSqlParameterSource params,
                                          AnaliticaFiltros filtros) {
        if (filtros.sucursalId() != null) {
            sql.append("AND i.sucursal_id = :sucursalId ");
            params.addValue("sucursalId", filtros.sucursalId());
        }
        if (filtros.categoriaId() != null) {
            sql.append("AND p.categoria_id = :categoriaId ");
            params.addValue("categoriaId", filtros.categoriaId());
        }
    }

    private String condicionInactividad() {
        return "(i.fecha_ultima_venta IS NULL OR i.fecha_ultima_venta < :fechaCorte)";
    }

    private LocalDateTime fechaCorteInactividad(int diasInactividad) {
        return LocalDate.now().minusDays(Math.max(1, diasInactividad)).atStartOfDay();
    }

    // ------------------------------------------------------------------
    // Filas internas
    // ------------------------------------------------------------------

    public record VentasTotalesRow(BigDecimal ventas, long facturas) {
    }

    public record VentaSucursalRow(Long sucursalId, String nombre, BigDecimal total, long facturas) {
    }

    public record TendenciaRow(LocalDate fecha, BigDecimal total, long facturas) {
    }

    public record AgotamientoResumenRow(long total, long riesgo) {
    }

    public record RiesgoRow(Long sucursalId,
                            String sucursal,
                            Long productoId,
                            String producto,
                            String categoria,
                            BigDecimal stockActual,
                            BigDecimal stockMinimo,
                            BigDecimal faltante) {
    }

    public record BajaRotacionResumenRow(BigDecimal capital, long productos) {
    }

    public record BajaRotacionCategoriaRow(String categoria, BigDecimal capital, long productos) {
    }

    public record BajaRotacionDetalleRow(Long sucursalId,
                                         String sucursal,
                                         Long productoId,
                                         String producto,
                                         String categoria,
                                         BigDecimal stockActual,
                                         BigDecimal costoPromedio,
                                         BigDecimal capital,
                                         LocalDate fechaUltimaVenta) {
    }

    public record MargenCategoriaRow(String categoria, BigDecimal ventas, BigDecimal costo) {
    }

    public record CumplimientoProveedorRow(Long proveedorId,
                                           String razonSocial,
                                           long recibidas,
                                           long aTiempo) {
    }
}
