-- V3: índices de apoyo para consultas analíticas y KPIs del Hito 6.

CREATE INDEX IF NOT EXISTS idx_detalle_venta_venta ON detalle_venta(venta_id);
CREATE INDEX IF NOT EXISTS idx_detalle_venta_producto ON detalle_venta(producto_id);
CREATE INDEX IF NOT EXISTS idx_pago_venta ON pago(venta_id);
CREATE INDEX IF NOT EXISTS idx_producto_categoria ON producto(categoria_id);
CREATE INDEX IF NOT EXISTS idx_orden_compra_proveedor ON orden_compra(proveedor_id);
CREATE INDEX IF NOT EXISTS idx_orden_compra_destino_fecha ON orden_compra(sucursal_destino_id, fecha_emision);
CREATE INDEX IF NOT EXISTS idx_orden_compra_entrega_real ON orden_compra(fecha_entrega_real);
CREATE INDEX IF NOT EXISTS idx_detalle_orden_compra_orden ON detalle_orden_compra(orden_compra_id);
