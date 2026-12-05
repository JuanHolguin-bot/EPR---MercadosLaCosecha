package com.lacosecha.erp.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Inserta en lote las filas generadas por {@link DemoSeedGenerator} respetando
 * el orden de dependencias de llaves foráneas.
 */
@Component
public class DemoSeedWriter {

    private static final Logger log = LoggerFactory.getLogger(DemoSeedWriter.class);
    private static final int BATCH = 1000;

    private final JdbcTemplate jdbc;

    public DemoSeedWriter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void escribir(SeedData data) {
        insertar("INSERT INTO categoria (id, nombre, descripcion) VALUES (?, ?, ?)", data.categorias);
        insertar("INSERT INTO proveedor (id, nit, razon_social, contacto_nombre, telefono) "
                + "VALUES (?, ?, ?, ?, ?)", data.proveedores);
        insertar("INSERT INTO producto (id, nombre, descripcion, categoria_id, unidad_medida, "
                + "precio_venta, perecedero) VALUES (?, ?, ?, ?, ?, ?, ?)", data.productos);
        insertar("INSERT INTO producto_proveedor (id, proveedor_id, producto_id, precio_compra, "
                + "tiempo_entrega_pactado_dias) VALUES (?, ?, ?, ?, ?)", data.productoProveedor);
        insertar("INSERT INTO cliente (id, tipo_documento, numero_documento, nombre, telefono, "
                + "email, fecha_primer_venta) VALUES (?, ?, ?, ?, ?, ?, ?)", data.clientes);
        insertar("INSERT INTO sesion_caja (id, sucursal_id, usuario_cajero_id, numero_caja, "
                + "fecha_apertura, fecha_cierre, monto_inicial, efectivo_sistema, "
                + "efectivo_declarado, digital_sistema) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                data.sesiones);
        insertar("INSERT INTO venta (id, numero_factura, sucursal_id, sesion_caja_id, cliente_id, "
                + "usuario_cajero_id, fecha_hora, subtotal, total_impuestos, total) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", data.ventas);
        insertar("INSERT INTO detalle_venta (id, venta_id, producto_id, cantidad, precio_unitario, "
                + "porcentaje_impuesto, subtotal) VALUES (?, ?, ?, ?, ?, ?, ?)", data.detallesVenta);
        insertar("INSERT INTO pago (id, venta_id, metodo_pago, monto, referencia_pasarela, estado) "
                + "VALUES (?, ?, ?, ?, ?, ?)", data.pagos);
        insertar("INSERT INTO inventario_sucursal (id, sucursal_id, producto_id, stock_actual, "
                + "stock_minimo, costo_promedio, stock_maximo, fecha_ultima_venta) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)", data.inventario);
        insertar("INSERT INTO orden_compra (id, codigo_orden, proveedor_id, sucursal_destino_id, "
                + "usuario_comprador_id, fecha_emision, fecha_entrega_estimada, fecha_entrega_real, "
                + "estado, observaciones_recepcion) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                data.ordenesCompra);
        insertar("INSERT INTO detalle_orden_compra (id, orden_compra_id, producto_id, "
                + "cantidad_solicitada, cantidad_recibida, costo_unitario) "
                + "VALUES (?, ?, ?, ?, ?, ?)", data.detallesOrdenCompra);
        insertar("INSERT INTO traslado_sucursal (id, sucursal_origen_id, sucursal_destino_id, "
                + "usuario_solicita_id, usuario_autoriza_id, fecha_solicitud, fecha_recepcion, estado) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)", data.traslados);
        insertar("INSERT INTO detalle_traslado (id, traslado_id, producto_id, cantidad_solicitada, "
                + "cantidad_recibida) VALUES (?, ?, ?, ?, ?)", data.detallesTraslado);
        insertar("INSERT INTO movimiento_inventario (id, inventario_sucursal_id, usuario_id, "
                + "tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, fecha_hora) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", data.movimientos);
    }

    private void insertar(String sql, List<Object[]> filas) {
        if (filas.isEmpty()) {
            return;
        }
        for (int inicio = 0; inicio < filas.size(); inicio += BATCH) {
            int fin = Math.min(inicio + BATCH, filas.size());
            jdbc.batchUpdate(sql, filas.subList(inicio, fin));
        }
        log.debug("Insertadas {} filas: {}", filas.size(), sql.substring(0, Math.min(60, sql.length())));
    }
}
