package com.lacosecha.erp.seed;

import java.util.ArrayList;
import java.util.List;

/**
 * Contenedor en memoria con las filas generadas por {@link DemoSeedGenerator}.
 * Cada lista contiene arreglos de objetos en el orden de columnas que espera
 * {@link DemoSeedWriter}.
 */
public class SeedData {

    public final List<Object[]> categorias = new ArrayList<>();
    public final List<Object[]> proveedores = new ArrayList<>();
    public final List<Object[]> productos = new ArrayList<>();
    public final List<Object[]> productoProveedor = new ArrayList<>();
    public final List<Object[]> clientes = new ArrayList<>();
    public final List<Object[]> sesiones = new ArrayList<>();
    public final List<Object[]> ventas = new ArrayList<>();
    public final List<Object[]> detallesVenta = new ArrayList<>();
    public final List<Object[]> pagos = new ArrayList<>();
    public final List<Object[]> inventario = new ArrayList<>();
    public final List<Object[]> ordenesCompra = new ArrayList<>();
    public final List<Object[]> detallesOrdenCompra = new ArrayList<>();
    public final List<Object[]> traslados = new ArrayList<>();
    public final List<Object[]> detallesTraslado = new ArrayList<>();
    public final List<Object[]> movimientos = new ArrayList<>();

    public long totalFilas() {
        return (long) categorias.size() + proveedores.size() + productos.size()
                + productoProveedor.size() + clientes.size() + sesiones.size()
                + ventas.size() + detallesVenta.size() + pagos.size()
                + inventario.size() + ordenesCompra.size() + detallesOrdenCompra.size()
                + traslados.size() + detallesTraslado.size() + movimientos.size();
    }

    public String resumen() {
        return "categorias=%d productos=%d inventario=%d proveedores=%d productoProveedor=%d "
                .formatted(categorias.size(), productos.size(), inventario.size(),
                        proveedores.size(), productoProveedor.size())
                + "clientes=%d sesiones=%d ventas=%d detallesVenta=%d pagos=%d "
                .formatted(clientes.size(), sesiones.size(), ventas.size(),
                        detallesVenta.size(), pagos.size())
                + "ordenes=%d detallesOrden=%d traslados=%d detallesTraslado=%d movimientos=%d"
                .formatted(ordenesCompra.size(), detallesOrdenCompra.size(),
                        traslados.size(), detallesTraslado.size(), movimientos.size());
    }
}
