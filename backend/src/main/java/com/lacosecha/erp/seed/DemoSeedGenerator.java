package com.lacosecha.erp.seed;

import com.lacosecha.erp.exception.BusinessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Generador determinista de datos de demostración. Toda la aleatoriedad usa
 * una semilla fija para que dos ejecuciones con la misma configuración
 * produzcan el mismo conjunto de datos.
 */
@Component
public class DemoSeedGenerator {

    private static final String[] NOMBRES_CATEGORIA = {
            "Abarrotes", "Lácteos", "Carnes", "Frutas y Verduras", "Panadería",
            "Bebidas", "Aseo", "Cuidado Personal", "Congelados", "Snacks"
    };

    private static final String[][] PRODUCTOS_POR_CATEGORIA = {
            {"Arroz", "Aceite", "Pasta", "Lentejas", "Fríjol", "Azúcar", "Sal", "Harina", "Atún", "Café", "Chocolate", "Galletas", "Cereal", "Salsa"},
            {"Leche", "Queso", "Yogur", "Mantequilla", "Crema", "Kumis", "Arequipe", "Huevos", "Leche en polvo", "Quesito", "Bebida láctea", "Helado", "Crema de leche", "Fórmula"},
            {"Pollo", "Carne de res", "Cerdo", "Chorizo", "Mortadela", "Jamón", "Salchicha", "Costilla", "Lomo", "Pechuga", "Carne molida", "Chuleta", "Tocino", "Rabas"},
            {"Manzana", "Banano", "Naranja", "Papa", "Tomate", "Cebolla", "Zanahoria", "Lechuga", "Aguacate", "Limón", "Mango", "Piña", "Yuca", "Mandarina"},
            {"Pan tajado", "Pandebono", "Croissant", "Tortilla", "Arepa", "Baguette", "Donut", "Ponqué", "Galleta", "Pan integral", "Buñuelo", "Almojábana", "Mogolla", "Tostada"},
            {"Gaseosa", "Agua", "Jugo", "Cerveza", "Té", "Café instantáneo", "Bebida energética", "Soda", "Malta", "Vino", "Aguardiente", "Leche saborizada", "Bebida hidratante", "Cóctel"},
            {"Jabón", "Detergente", "Limpiador", "Blanqueador", "Suavizante", "Esponja", "Bolsa basura", "Desinfectante", "Lavaloza", "Cera", "Ambientador", "Escoba", "Trapeador", "Guantes"},
            {"Shampoo", "Jabón de baño", "Crema dental", "Desodorante", "Papel higiénico", "Toallas", "Afeitadora", "Locación", "Talco", "Cepillo", "Hilo dental", "Pañales", "Protector solar", "Maquillaje"},
            {"Pizza", "Papas fritas", "Nuggets", "Verduras", "Helado", "Pescado", "Camarón", "Empanada", "Lasagna", "Frutas", "Pollo", "Hamburguesa", "Croquetas", "Postre"},
            {"Papas", "Chocolatina", "Maní", "Maíz pira", "Galleta", "Gomitas", "Cerveza artesanal", "Frutos secos", "Barra", "Chicle", "Nachos", "Pretzel", "Bombones", "Pasabocas"}
    };

    private static final double[][] RANGO_PRECIO = {
            {2500, 18000}, {3000, 15000}, {8000, 45000}, {1500, 9000}, {2000, 12000},
            {2000, 20000}, {4000, 30000}, {5000, 40000}, {6000, 35000}, {1500, 12000}
    };

    private static final double[][] RANGO_MARGEN = {
            {18, 24}, {20, 26}, {24, 32}, {26, 34}, {22, 30},
            {20, 28}, {18, 25}, {22, 30}, {20, 28}, {25, 33}
    };

    private static final String[] MARCAS = {"La Cosecha", "Campo Verde", "Del Valle", "El Trigal", "Sabores", "Doña Rosa", "La Finca", "Premium" };
    private static final String[] PRESENTACIONES = {"500 g", "1 kg", "1 L", "Unidad", "Paquete", "Caja", "Botella", "Bolsa"};
    private static final String[] METODOS_PAGO = {"EFECTIVO", "EFECTIVO", "EFECTIVO", "EFECTIVO", "TARJETA", "TARJETA", "TARJETA", "TRANSFERENCIA", "TRANSFERENCIA", "QR"};

    private final DemoSeedProperties properties;
    private final JdbcTemplate jdbc;

    public DemoSeedGenerator(DemoSeedProperties properties, JdbcTemplate jdbc) {
        this.properties = properties;
        this.jdbc = jdbc;
    }

    // ------------------------------------------------------------------
    // Modelos internos
    // ------------------------------------------------------------------

    private record SucursalInfo(long id, String nombre) {
    }

    private record UsuarioInfo(long id, String rol) {
    }

    private record ProductoGen(long id, long categoriaId, String nombre, BigDecimal precio, BigDecimal costo) {
    }

    private record ProveedorGen(long id, String razonSocial, double confiabilidad, List<ProductoGen> productos) {
    }

    private static final class SesionGen {
        long id;
        long sucursalId;
        long cajeroId;
        String numeroCaja;
        LocalDateTime apertura;
        LocalDateTime cierre;
        BigDecimal montoInicial;
        BigDecimal efectivo = BigDecimal.ZERO;
        BigDecimal digital = BigDecimal.ZERO;
    }

    private static final class InventarioGen {
        long id;
        long sucursalId;
        long productoId;
        BigDecimal stock;
        BigDecimal stockMinimo;
        BigDecimal costo;
        BigDecimal stockMaximo;
        LocalDateTime ultimaVenta;
        boolean muerto;
    }

    // ------------------------------------------------------------------
    // Generación principal
    // ------------------------------------------------------------------

    public SeedData generar() {
        Random random = new Random(properties.getRandomSeed());
        SeedData data = new SeedData();
        LocalDate hoy = LocalDate.now();

        List<SucursalInfo> sucursales = jdbc.query(
                "SELECT id, nombre FROM sucursal ORDER BY id",
                (rs, i) -> new SucursalInfo(rs.getLong(1), rs.getString(2)));
        if (sucursales.isEmpty()) {
            throw new BusinessException("No hay sucursales: ejecute las migraciones antes del seed");
        }

        List<UsuarioInfo> usuarios = jdbc.query(
                "SELECT id, rol FROM usuario ORDER BY id",
                (rs, i) -> new UsuarioInfo(rs.getLong(1), rs.getString(2).toUpperCase()));
        if (usuarios.isEmpty()) {
            throw new BusinessException("No hay usuarios: ejecute scripts/crear-usuarios-prueba.ps1 antes del seed");
        }
        List<Long> cajeros = usuarios.stream()
                .filter(u -> "CAJERO".equals(u.rol()))
                .map(UsuarioInfo::id)
                .toList();
        if (cajeros.isEmpty()) {
            cajeros = usuarios.stream().map(UsuarioInfo::id).toList();
        }
        long compradorId = usuarios.stream()
                .filter(u -> "JEFE_COMPRAS".equals(u.rol()))
                .map(UsuarioInfo::id).findFirst()
                .orElse(usuarios.stream().filter(u -> "GERENCIA".equals(u.rol()))
                        .map(UsuarioInfo::id).findFirst().orElse(usuarios.get(0).id()));

        // 1) Catálogo.
        long categoriaId = nextId("categoria");
        List<long[]> categoriasIds = new ArrayList<>();
        for (int i = 0; i < NOMBRES_CATEGORIA.length; i++) {
            long id = categoriaId++;
            categoriasIds.add(new long[]{id, i});
            data.categorias.add(new Object[]{id, NOMBRES_CATEGORIA[i], "Categoría " + NOMBRES_CATEGORIA[i]});
        }

        List<ProductoGen> productos = new ArrayList<>();
        long productoId = nextId("producto");
        int porCategoria = Math.max(1, properties.getProductos() / NOMBRES_CATEGORIA.length);
        for (long[] cat : categoriasIds) {
            int indiceCat = (int) cat[1];
            for (int j = 0; j < porCategoria; j++) {
                String base = PRODUCTOS_POR_CATEGORIA[indiceCat][j % PRODUCTOS_POR_CATEGORIA[indiceCat].length];
                String marca = MARCAS[random.nextInt(MARCAS.length)];
                String presentacion = PRESENTACIONES[random.nextInt(PRESENTACIONES.length)];
                String nombre = base + " " + marca + " " + presentacion;
                double precio = aleatorio(random, RANGO_PRECIO[indiceCat][0], RANGO_PRECIO[indiceCat][1]);
                double margen = aleatorio(random, RANGO_MARGEN[indiceCat][0], RANGO_MARGEN[indiceCat][1]) / 100.0;
                BigDecimal precioBd = money(precio);
                // El margen del KPI se mide sobre la venta sin IVA; el costo se calcula
                // sobre la base (precio de vitrina / 1.19) para que el margen sea real.
                BigDecimal costoBd = money(precio / 1.19 * (1 - margen));
                ProductoGen producto = new ProductoGen(productoId++, cat[0], nombre, precioBd, costoBd);
                productos.add(producto);
                data.productos.add(new Object[]{
                        producto.id(), producto.nombre(), "Producto de demostración",
                        producto.categoriaId(), "UND", producto.precio(),
                        indiceCat == 2 || indiceCat == 3 || indiceCat == 4 || indiceCat == 8
                });
            }
        }

        // 2) Proveedores y su portafolio.
        double[] perfiles = {0.98, 0.94, 0.90, 0.85, 0.78, 0.68, 0.55};
        List<ProveedorGen> proveedores = new ArrayList<>();
        long proveedorId = nextId("proveedor");
        long productoProveedorId = nextId("producto_proveedor");
        for (int i = 0; i < properties.getProveedores(); i++) {
            double confiabilidad = perfiles[random.nextInt(perfiles.length)];
            String razon = "Proveedor " + (i + 1) + " " + MARCAS[random.nextInt(MARCAS.length)];
            List<ProductoGen> portafolio = new ArrayList<>();
            int cantidad = 3 + random.nextInt(6);
            Set<Long> usados = new HashSet<>();
            while (portafolio.size() < cantidad) {
                ProductoGen p = productos.get(random.nextInt(productos.size()));
                if (!usados.add(p.id())) {
                    continue;
                }
                portafolio.add(p);
                data.productoProveedor.add(new Object[]{
                        productoProveedorId++, proveedorId, p.id(),
                        p.costo(), 1 + random.nextInt(10)
                });
            }
            proveedores.add(new ProveedorGen(proveedorId++, razon, confiabilidad, portafolio));
            data.proveedores.add(new Object[]{proveedores.get(proveedores.size() - 1).id(),
                    "NIT-" + (900000000 + i), razon, "Contacto " + (i + 1),
                    "300" + (1000000 + random.nextInt(8999999))});
        }

        // 3) Clientes.
        String[] nombres = {"Ana", "Luis", "María", "Carlos", "Sofía", "Jorge", "Camila", "Andrés", "Valentina", "Felipe"};
        String[] apellidos = {"Gómez", "Rodríguez", "Martínez", "López", "García", "Pérez", "Sánchez", "Ramírez"};
        List<long[]> clienteIds = new ArrayList<>();
        long clienteId = nextId("cliente");
        for (int i = 0; i < properties.getClientes(); i++) {
            long id = clienteId++;
            clienteIds.add(new long[]{id, 0});
            String nombre = nombres[random.nextInt(nombres.length)] + " " + apellidos[random.nextInt(apellidos.length)];
            data.clientes.add(new Object[]{
                    id, "CC", String.valueOf(1000000000L + i), nombre,
                    "300" + (1000000 + random.nextInt(8999999)),
                    "cliente" + i + "@demo.local", null
            });
        }

        // 4) Inventario: combos (sucursal, producto) y combos "muertos".
        List<long[]> combos = new ArrayList<>();
        for (SucursalInfo s : sucursales) {
            for (ProductoGen p : productos) {
                combos.add(new long[]{s.id(), p.id()});
            }
        }
        Set<Long> combosMuertos = new HashSet<>();
        List<long[]> barajados = new ArrayList<>(combos);
        Collections.shuffle(barajados, random);
        int muertos = (int) Math.round(combos.size() * 0.11);
        for (int i = 0; i < muertos && i < barajados.size(); i++) {
            combosMuertos.add(clave(barajados.get(i)[0], barajados.get(i)[1]));
        }
        Set<Long> combosAgotados = new HashSet<>();
        int agotados = (int) Math.round(combos.size() * 0.13);
        for (long[] combo : barajados) {
            if (combosAgotados.size() >= agotados) {
                break;
            }
            if (!combosMuertos.contains(clave(combo[0], combo[1]))) {
                combosAgotados.add(clave(combo[0], combo[1]));
            }
        }

        // 5) Sesiones de caja: 2 por sucursal y día.
        long sesionId = nextId("sesion_caja");
        Map<String, SesionGen[]> sesionesPorDia = new HashMap<>();
        List<SesionGen> sesiones = new ArrayList<>();
        LocalDate inicio = hoy.minusDays(Math.max(1, properties.getDias()) - 1L);
        for (SucursalInfo sucursal : sucursales) {
            for (LocalDate dia = inicio; !dia.isAfter(hoy); dia = dia.plusDays(1)) {
                SesionGen manana = nuevaSesion(sesionId++, sucursal.id(),
                        cajeros.get(random.nextInt(cajeros.size())), "CAJA-01",
                        dia.atTime(8, 0), dia.atTime(15, 0), random);
                SesionGen tarde = nuevaSesion(sesionId++, sucursal.id(),
                        cajeros.get(random.nextInt(cajeros.size())), "CAJA-02",
                        dia.atTime(15, 0), dia.atTime(21, 0), random);
                // La última sesión de la tarde de la primera sucursal queda abierta.
                if (dia.equals(hoy) && sucursal.id() == sucursales.get(0).id()) {
                    tarde.cierre = null;
                }
                sesionesPorDia.put(claveSesion(sucursal.id(), dia), new SesionGen[]{manana, tarde});
                sesiones.add(manana);
                sesiones.add(tarde);
            }
        }

        // 6) Ventas, detalles y pagos.
        long ventaId = nextId("venta");
        long detalleVentaId = nextId("detalle_venta");
        long pagoId = nextId("pago");
        Map<Long, LocalDateTime> ultimaVenta = new HashMap<>();
        Map<Long, LocalDate> primeraVentaCliente = new HashMap<>();
        Map<Long, Object[]> ventaInfo = new HashMap<>();
        Map<Long, Object[]> ordenInfo = new HashMap<>();
        double[] participacion = {0.34, 0.28, 0.19, 0.19};
        int totalVentas = Math.max(1, properties.getVentas());
        double baseDiaria = totalVentas / (double) Math.max(1, properties.getDias());

        for (LocalDate dia = inicio; !dia.isAfter(hoy); dia = dia.plusDays(1)) {
            double estacion = factorEstacional(dia);
            double finDeSemana = (dia.getDayOfWeek().getValue() >= 6) ? 1.2 : 1.0;
            for (int s = 0; s < sucursales.size(); s++) {
                SucursalInfo sucursal = sucursales.get(s);
                SesionGen[] sesionesDia = sesionesPorDia.get(claveSesion(sucursal.id(), dia));
                if (sesionesDia == null) {
                    continue;
                }
                double share = participacion[Math.min(s, participacion.length - 1)];
                int cantidadVentas = (int) Math.round(baseDiaria * share * estacion * finDeSemana
                        * (0.75 + random.nextDouble() * 0.5));
                for (int v = 0; v < cantidadVentas; v++) {
                    int hora = 8 + random.nextInt(13);
                    SesionGen sesion = hora < 15 ? sesionesDia[0] : sesionesDia[1];
                    LocalDateTime fecha = dia.atTime(hora, random.nextInt(60), random.nextInt(60));

                    int lineas = 1 + random.nextInt(4);
                    Set<Long> elegidos = new HashSet<>();
                    BigDecimal total = BigDecimal.ZERO;
                    List<Object[]> lineasVenta = new ArrayList<>();
                    for (int l = 0; l < lineas; l++) {
                        ProductoGen producto = productos.get(random.nextInt(productos.size()));
                        if (!elegidos.add(producto.id())
                                || combosMuertos.contains(clave(sucursal.id(), producto.id()))) {
                            continue;
                        }
                        int cantidad = (s == 1 ? 1 + random.nextInt(3) : 1 + random.nextInt(2));
                        BigDecimal subtotal = producto.precio()
                                .multiply(BigDecimal.valueOf(cantidad))
                                .setScale(2, RoundingMode.HALF_UP);
                        total = total.add(subtotal);
                        lineasVenta.add(new Object[]{
                                detalleVentaId++, ventaId, producto.id(),
                                BigDecimal.valueOf(cantidad).setScale(3),
                                producto.precio(), money(19.0), subtotal
                        });
                        ultimaVenta.merge(clave(sucursal.id(), producto.id()), fecha,
                                (a, b) -> a.isAfter(b) ? a : b);
                    }
                    if (lineasVenta.isEmpty()) {
                        continue;
                    }

                    BigDecimal base = total.divide(BigDecimal.valueOf(1.19), 2, RoundingMode.HALF_UP);
                    BigDecimal impuestos = total.subtract(base).setScale(2, RoundingMode.HALF_UP);
                    Long cliente = random.nextDouble() < 0.4
                            ? clienteIds.get(random.nextInt(clienteIds.size()))[0] : null;
                    if (cliente != null) {
                        primeraVentaCliente.merge(cliente, dia,
                                (a, b) -> a.isBefore(b) ? a : b);
                    }
                    String metodo = METODOS_PAGO[random.nextInt(METODOS_PAGO.length)];

                    data.ventas.add(new Object[]{
                            ventaId, "FAC-%02d-%06d".formatted(sucursal.id(), ventaId),
                            sucursal.id(), sesion.id, cliente, sesion.cajeroId,
                            fecha, base, impuestos, total
                    });
                    ventaInfo.put(ventaId, new Object[]{sucursal.id(), sesion.cajeroId, fecha});
                    data.detallesVenta.addAll(lineasVenta);
                    data.pagos.add(new Object[]{
                            pagoId++, ventaId, metodo, total,
                            "REF-" + ventaId, "APROBADO"
                    });

                    if ("EFECTIVO".equals(metodo)) {
                        sesion.efectivo = sesion.efectivo.add(total);
                    } else {
                        sesion.digital = sesion.digital.add(total);
                    }
                    ventaId++;
                }
            }
        }

        for (SesionGen sesion : sesiones) {
            BigDecimal declarado = sesion.cierre == null ? null
                    : sesion.efectivo.add(money(random.nextInt(9) == 0
                    ? -(500 + random.nextInt(4000))
                    : 0));
            data.sesiones.add(new Object[]{
                    sesion.id, sesion.sucursalId, sesion.cajeroId, sesion.numeroCaja,
                    sesion.apertura, sesion.cierre, sesion.montoInicial,
                    sesion.efectivo, declarado, sesion.digital
            });
        }

        // Actualizar fecha_primer_venta de clientes ya generados.
        for (Object[] fila : data.clientes) {
            Long id = (Long) fila[0];
            LocalDate fecha = primeraVentaCliente.get(id);
            if (fecha != null) {
                fila[6] = fecha;
            }
        }

        // 7) Inventario final: agotados, baja rotación y stock normal.
        long inventarioId = nextId("inventario_sucursal");
        Map<Long, InventarioGen> inventarioPorCombo = new HashMap<>();
        for (SucursalInfo sucursal : sucursales) {
            for (ProductoGen producto : productos) {
                long clave = clave(sucursal.id(), producto.id());
                BigDecimal factor = BigDecimal.valueOf(0.97 + random.nextDouble() * 0.08);
                InventarioGen inv = new InventarioGen();
                inv.id = inventarioId++;
                inv.sucursalId = sucursal.id();
                inv.productoId = producto.id();
                inv.stockMinimo = BigDecimal.valueOf(5 + random.nextInt(21)).setScale(3);
                inv.stockMaximo = inv.stockMinimo.add(BigDecimal.valueOf(60 + random.nextInt(140))).setScale(3);
                inv.costo = producto.costo().multiply(factor).setScale(2, RoundingMode.HALF_UP);
                inv.ultimaVenta = ultimaVenta.get(clave);

                if (combosMuertos.contains(clave)) {
                    inv.muerto = true;
                    inv.stock = BigDecimal.valueOf(80 + random.nextInt(141)).setScale(3);
                    inv.ultimaVenta = random.nextBoolean() ? null
                            : LocalDateTime.now().minusDays(60 + random.nextInt(90));
                } else if (combosAgotados.contains(clave)) {
                    int valor = random.nextInt(10) < 4 ? 0 : random.nextInt(Math.max(1, inv.stockMinimo.intValue()));
                    inv.stock = BigDecimal.valueOf(valor).setScale(3);
                } else {
                    inv.stock = inv.stockMinimo.add(BigDecimal.valueOf(30 + random.nextInt(120))).setScale(3);
                }

                inventarioPorCombo.put(clave, inv);
                data.inventario.add(new Object[]{
                        inv.id, inv.sucursalId, inv.productoId, inv.stock,
                        inv.stockMinimo, inv.costo, inv.stockMaximo, inv.ultimaVenta
                });
            }
        }

        // 8) Órdenes de compra y recepciones.
        long ordenId = nextId("orden_compra");
        long detalleOrdenId = nextId("detalle_orden_compra");
        List<String> estadosOrden = new ArrayList<>();
        agregarEstados(estadosOrden, "RECIBIDA_COMPLETA", 200);
        agregarEstados(estadosOrden, "RECIBIDA_PARCIAL", 40);
        agregarEstados(estadosOrden, "ENVIADA", 30);
        agregarEstados(estadosOrden, "RETRASADA", 20);
        agregarEstados(estadosOrden, "CANCELADA", 15);
        agregarEstados(estadosOrden, "BORRADOR", 15);
        Collections.shuffle(estadosOrden, random);

        for (String estado : estadosOrden) {
            ProveedorGen proveedor = proveedores.get(random.nextInt(proveedores.size()));
            SucursalInfo sucursal = sucursales.get(random.nextInt(sucursales.size()));
            LocalDate emision = hoy.minusDays(random.nextInt(Math.max(1, properties.getDias())));
            LocalDate estimada = emision.plusDays(1 + random.nextInt(10));
            LocalDate real = null;
            if ("RECIBIDA_COMPLETA".equals(estado) || "RECIBIDA_PARCIAL".equals(estado)) {
                boolean aTiempo = random.nextDouble() < proveedor.confiabilidad();
                real = aTiempo
                        ? estimada.minusDays(random.nextInt(3))
                        : estimada.plusDays(1 + random.nextInt(7));
                if (real.isAfter(hoy)) {
                    real = hoy;
                }
            } else if ("RETRASADA".equals(estado)) {
                estimada = hoy.minusDays(1 + random.nextInt(20));
            }

            LocalDateTime fechaEmision = emision.atTime(8 + random.nextInt(6), random.nextInt(60));
            LocalDateTime fechaReal = real == null ? null : real.atTime(9 + random.nextInt(6), random.nextInt(60));
            long id = ordenId++;
            data.ordenesCompra.add(new Object[]{
                    id, "OC-%06d".formatted(id), proveedor.id(), sucursal.id(), compradorId,
                    fechaEmision, estimada, fechaReal, estado, null
            });
            ordenInfo.put(id, new Object[]{sucursal.id(), fechaReal});

            int lineas = 2 + random.nextInt(5);
            for (int l = 0; l < lineas && l < proveedor.productos().size(); l++) {
                ProductoGen producto = proveedor.productos().get(l);
                int solicitada = 20 + random.nextInt(181);
                int recibida = 0;
                if ("RECIBIDA_COMPLETA".equals(estado)) {
                    recibida = solicitada;
                } else if ("RECIBIDA_PARCIAL".equals(estado)) {
                    recibida = Math.max(1, (int) Math.round(solicitada * (0.4 + random.nextDouble() * 0.4)));
                }
                data.detallesOrdenCompra.add(new Object[]{
                        detalleOrdenId++, id, producto.id(),
                        BigDecimal.valueOf(solicitada).setScale(3),
                        BigDecimal.valueOf(recibida).setScale(3),
                        producto.costo()
                });
            }
        }

        // 9) Traslados entre sucursales.
        long trasladoId = nextId("traslado_sucursal");
        long detalleTrasladoId = nextId("detalle_traslado");
        List<String> estadosTraslado = new ArrayList<>();
        agregarEstados(estadosTraslado, "SOLICITADO", 8);
        agregarEstados(estadosTraslado, "AUTORIZADO", 8);
        agregarEstados(estadosTraslado, "EN_TRANSITO", 8);
        agregarEstados(estadosTraslado, "RECIBIDO", 20);
        agregarEstados(estadosTraslado, "RECHAZADO", 4);
        Collections.shuffle(estadosTraslado, random);

        for (String estado : estadosTraslado) {
            int oi = random.nextInt(sucursales.size());
            int di = (oi + 1 + random.nextInt(sucursales.size() - 1)) % sucursales.size();
            SucursalInfo origen = sucursales.get(oi);
            SucursalInfo destino = sucursales.get(di);
            LocalDate solicitud = hoy.minusDays(random.nextInt(Math.max(1, properties.getDias())));
            LocalDateTime fechaSolicitud = solicitud.atTime(9 + random.nextInt(5), random.nextInt(60));
            LocalDateTime fechaRecepcion = "RECIBIDO".equals(estado)
                    ? solicitud.plusDays(1 + random.nextInt(4)).atTime(10 + random.nextInt(6), random.nextInt(60))
                    : null;
            Long autoriza = "SOLICITADO".equals(estado) || "RECHAZADO".equals(estado)
                    ? null : cajeros.get(random.nextInt(cajeros.size()));
            long id = trasladoId++;
            data.traslados.add(new Object[]{
                    id, origen.id(), destino.id(), compradorId, autoriza,
                    fechaSolicitud, fechaRecepcion, estado
            });
            int lineas = 1 + random.nextInt(3);
            for (int l = 0; l < lineas; l++) {
                ProductoGen producto = productos.get(random.nextInt(productos.size()));
                int cantidad = 5 + random.nextInt(40);
                int recibida = "RECIBIDO".equals(estado) ? cantidad : 0;
                data.detallesTraslado.add(new Object[]{
                        detalleTrasladoId++, id, producto.id(),
                        BigDecimal.valueOf(cantidad).setScale(3),
                        BigDecimal.valueOf(recibida).setScale(3)
                });
            }
        }

        // 10) Movimientos de inventario.
        long movimientoId = nextId("movimiento_inventario");
        for (Object[] detalle : data.detallesVenta) {
            long venta = (Long) detalle[1];
            long producto = (Long) detalle[2];
            Object[] info = ventaInfo.get(venta);
            if (info == null) {
                continue;
            }
            long sucursal = (Long) info[0];
            long cajero = (Long) info[1];
            LocalDateTime fecha = (LocalDateTime) info[2];
            InventarioGen inv = inventarioPorCombo.get(clave(sucursal, producto));
            if (inv == null) {
                continue;
            }
            BigDecimal cantidad = (BigDecimal) detalle[3];
            data.movimientos.add(new Object[]{
                    movimientoId++, inv.id, cajero, "SALIDA_VENTA", cantidad,
                    inv.stock.add(cantidad), inv.stock, "Venta POS", fecha
            });
        }
        for (Object[] detalleOrden : data.detallesOrdenCompra) {
            long orden = (Long) detalleOrden[1];
            BigDecimal recibida = (BigDecimal) detalleOrden[4];
            if (recibida.signum() <= 0) {
                continue;
            }
            Object[] info = ordenInfo.get(orden);
            if (info == null || info[1] == null) {
                continue;
            }
            long sucursal = (Long) info[0];
            long producto = (Long) detalleOrden[2];
            LocalDateTime fecha = (LocalDateTime) info[1];
            InventarioGen inv = inventarioPorCombo.get(clave(sucursal, producto));
            if (inv == null) {
                continue;
            }
            data.movimientos.add(new Object[]{
                    movimientoId++, inv.id, compradorId, "ENTRADA_COMPRA", recibida,
                    inv.stock, inv.stock.add(recibida), "Recepción de orden de compra", fecha
            });
        }
        String[] tiposAjuste = {"MERMA", "VENCIMIENTO", "AJUSTE_CONTEO"};
        for (int i = 0; i < 300; i++) {
            InventarioGen inv = data.inventario.isEmpty() ? null
                    : inventarioPorCombo.get(clave(
                    sucursales.get(random.nextInt(sucursales.size())).id(),
                    productos.get(random.nextInt(productos.size())).id()));
            if (inv == null) {
                continue;
            }
            BigDecimal cantidad = BigDecimal.valueOf(1 + random.nextInt(15)).setScale(3);
            String tipo = tiposAjuste[random.nextInt(tiposAjuste.length)];
            data.movimientos.add(new Object[]{
                    movimientoId++, inv.id, cajeros.get(random.nextInt(cajeros.size())), tipo, cantidad,
                    inv.stock, inv.stock.subtract(cantidad).max(BigDecimal.ZERO), "Ajuste de inventario",
                    hoy.minusDays(random.nextInt(Math.max(1, properties.getDias())))
                            .atTime(8 + random.nextInt(10), random.nextInt(60))
            });
        }

        return data;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private SesionGen nuevaSesion(long id, long sucursalId, long cajeroId, String caja,
                                  LocalDateTime apertura, LocalDateTime cierre, Random random) {
        SesionGen sesion = new SesionGen();
        sesion.id = id;
        sesion.sucursalId = sucursalId;
        sesion.cajeroId = cajeroId;
        sesion.numeroCaja = caja;
        sesion.apertura = apertura;
        sesion.cierre = cierre;
        sesion.montoInicial = money(50000 + random.nextInt(100000));
        return sesion;
    }

    private long nextId(String tabla) {
        Long max = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM " + tabla, Long.class);
        return (max == null ? 0 : max) + 1;
    }

    private static long clave(long sucursalId, long productoId) {
        return sucursalId * 1_000_000L + productoId;
    }

    private static String claveSesion(long sucursalId, LocalDate dia) {
        return sucursalId + "|" + dia;
    }

    private static void agregarEstados(List<String> lista, String estado, int cantidad) {
        for (int i = 0; i < cantidad; i++) {
            lista.add(estado);
        }
    }

    private static double factorEstacional(LocalDate dia) {
        return switch (dia.getMonthValue()) {
            case 11 -> 1.15;
            case 12 -> 1.30;
            case 1 -> 0.85;
            default -> 1.0;
        };
    }

    private static double aleatorio(Random random, double min, double max) {
        return min + random.nextDouble() * (max - min);
    }

    private static BigDecimal money(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP);
    }
}
