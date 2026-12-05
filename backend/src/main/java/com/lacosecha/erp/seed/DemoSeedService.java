package com.lacosecha.erp.seed;

import com.lacosecha.erp.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

/**
 * Orquesta el seed de demostración: validaciones, limpieza opcional,
 * generación e inserción por lotes.
 */
@Service
public class DemoSeedService {

    private static final Logger log = LoggerFactory.getLogger(DemoSeedService.class);

    private static final String[] TABLAS_TRANSACCIONALES = {
            "movimiento_inventario", "pago", "detalle_venta", "venta", "sesion_caja",
            "detalle_traslado", "traslado_sucursal", "detalle_orden_compra",
            "orden_compra", "inventario_sucursal", "producto_proveedor",
            "producto", "categoria", "proveedor", "cliente"
    };

    private static final String[] TABLAS_CON_SECUENCIA = {
            "categoria", "proveedor", "producto", "producto_proveedor", "cliente",
            "sesion_caja", "venta", "detalle_venta", "pago", "inventario_sucursal",
            "orden_compra", "detalle_orden_compra", "traslado_sucursal",
            "detalle_traslado", "movimiento_inventario"
    };

    private final DemoSeedProperties properties;
    private final DemoSeedGenerator generator;
    private final DemoSeedWriter writer;
    private final JdbcTemplate jdbc;
    private final DataSource dataSource;

    public DemoSeedService(DemoSeedProperties properties,
                           DemoSeedGenerator generator,
                           DemoSeedWriter writer,
                           JdbcTemplate jdbc,
                           DataSource dataSource) {
        this.properties = properties;
        this.generator = generator;
        this.writer = writer;
        this.jdbc = jdbc;
        this.dataSource = dataSource;
    }

    public boolean habilitado() {
        return properties.isEnabled();
    }

    @Transactional
    public String ejecutar() {
        long ventasExistentes = contar("venta");
        if (ventasExistentes > 0) {
            if (!properties.isReset()) {
                throw new BusinessException(
                        "Ya existen " + ventasExistentes + " ventas. Use APP_SEED_DEMO_RESET=true "
                                + "para borrar los datos transaccionales y regenerarlos.");
            }
            log.info("Borrando datos transaccionales existentes...");
            resetear();
        }

        log.info("Generando datos de demostración (seed={}, días={}, ventas objetivo={})...",
                properties.getRandomSeed(), properties.getDias(), properties.getVentas());
        SeedData data = generator.generar();
        log.info("Generadas {} filas. Insertando en lote...", data.totalFilas());
        writer.escribir(data);
        reiniciarSecuencias();

        String resumen = data.resumen();
        log.info("Seed completado: {}", resumen);
        log.info("KPIs de referencia: {}", resumenKpis());
        return resumen;
    }

    public void resetear() {
        for (String tabla : TABLAS_TRANSACCIONALES) {
            jdbc.execute("DELETE FROM " + tabla);
        }
    }

    public String resumenKpis() {
        try {
            Long facturas = jdbc.queryForObject("SELECT COUNT(*) FROM venta", Long.class);
            java.math.BigDecimal total = jdbc.queryForObject(
                    "SELECT COALESCE(SUM(total), 0) FROM venta", java.math.BigDecimal.class);
            java.math.BigDecimal ticket = (facturas == null || facturas == 0 || total == null)
                    ? java.math.BigDecimal.ZERO
                    : total.divide(java.math.BigDecimal.valueOf(facturas), 2, java.math.RoundingMode.HALF_UP);
            Long productosInv = jdbc.queryForObject("SELECT COUNT(*) FROM inventario_sucursal", Long.class);
            Long agotados = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM inventario_sucursal WHERE stock_actual <= stock_minimo", Long.class);
            java.math.BigDecimal capital = jdbc.queryForObject(
                    "SELECT COALESCE(SUM(stock_actual * costo_promedio), 0) FROM inventario_sucursal "
                            + "WHERE stock_actual > 0 AND (fecha_ultima_venta IS NULL OR fecha_ultima_venta < ?)",
                    java.math.BigDecimal.class, java.time.LocalDateTime.now().minusDays(30));
            Long ordenes = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM orden_compra WHERE estado IN ('RECIBIDA_COMPLETA','RECIBIDA_PARCIAL') "
                            + "AND fecha_entrega_real IS NOT NULL", Long.class);
            Long aTiempo = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM orden_compra WHERE estado = 'RECIBIDA_COMPLETA' "
                            + "AND CAST(fecha_entrega_real AS DATE) <= fecha_entrega_estimada", Long.class);
            return "ventas=%s facturas=%s ticketPromedio=%s inventario=%s agotados=%s(%s%%) "
                    .formatted(total, facturas, ticket, productosInv, agotados,
                            porcentaje(agotados, productosInv))
                    + "capitalInmovilizado=%s ordenesRecibidas=%s aTiempo=%s(%s%%)"
                    .formatted(capital, ordenes, aTiempo, porcentaje(aTiempo, ordenes));
        } catch (RuntimeException ex) {
            return "No se pudieron calcular los KPIs de referencia: " + ex.getMessage();
        }
    }

    private Long contar(String tabla) {
        Long valor = jdbc.queryForObject("SELECT COUNT(*) FROM " + tabla, Long.class);
        return valor == null ? 0 : valor;
    }

    private static String porcentaje(Long numerador, Long denominador) {
        if (denominador == null || denominador == 0 || numerador == null) {
            return "0.00";
        }
        return java.math.BigDecimal.valueOf(numerador)
                .multiply(java.math.BigDecimal.valueOf(100))
                .divide(java.math.BigDecimal.valueOf(denominador), 2, java.math.RoundingMode.HALF_UP)
                .toPlainString();
    }

    private void reiniciarSecuencias() {
        if (!esPostgres()) {
            return;
        }
        for (String tabla : TABLAS_CON_SECUENCIA) {
            try {
                jdbc.execute("SELECT setval(pg_get_serial_sequence('" + tabla + "', 'id'), "
                        + "COALESCE((SELECT MAX(id) FROM " + tabla + "), 1))");
            } catch (RuntimeException ex) {
                log.warn("No se pudo reiniciar la secuencia de {}: {}", tabla, ex.getMessage());
            }
        }
    }

    private boolean esPostgres() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.getMetaData().getDatabaseProductName().toLowerCase().contains("postgres");
        } catch (Exception ex) {
            return false;
        }
    }
}
