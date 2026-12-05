package com.lacosecha.erp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lacosecha.erp.dto.analitica.DashboardResponse;
import com.lacosecha.erp.service.AnaliticaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AnaliticaIntegrationTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 1, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 1, 31);

    @Autowired
    private AnaliticaService analiticaService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Long adminId;

    @BeforeEach
    void prepararDatos() {
        adminId = jdbc.queryForObject(
                "SELECT id FROM usuario WHERE nombre_usuario = 'admin'", Long.class);

        jdbc.update("INSERT INTO categoria (id, nombre, descripcion) VALUES (9001, 'Cat A', 'A')");
        jdbc.update("INSERT INTO categoria (id, nombre, descripcion) VALUES (9002, 'Cat B', 'B')");

        jdbc.update("INSERT INTO producto (id, nombre, descripcion, categoria_id, unidad_medida, precio_venta, perecedero) "
                + "VALUES (9001, 'Producto A', 'A', 9001, 'UND', 1190.00, FALSE)");
        jdbc.update("INSERT INTO producto (id, nombre, descripcion, categoria_id, unidad_medida, precio_venta, perecedero) "
                + "VALUES (9002, 'Producto B', 'B', 9002, 'UND', 2380.00, FALSE)");

        // Inventario: una fila en riesgo (stock 0) y dos con capital inmovilizado.
        jdbc.update("INSERT INTO inventario_sucursal (id, sucursal_id, producto_id, stock_actual, stock_minimo, "
                + "costo_promedio, stock_maximo, fecha_ultima_venta) "
                + "VALUES (9001, 1, 9001, 0, 10, 600.00, 100, ?)", LocalDateTime.now().minusDays(1));
        jdbc.update("INSERT INTO inventario_sucursal (id, sucursal_id, producto_id, stock_actual, stock_minimo, "
                + "costo_promedio, stock_maximo, fecha_ultima_venta) "
                + "VALUES (9002, 1, 9002, 50, 5, 1200.00, 200, ?)", LocalDateTime.now().minusDays(100));
        jdbc.update("INSERT INTO inventario_sucursal (id, sucursal_id, producto_id, stock_actual, stock_minimo, "
                + "costo_promedio, stock_maximo, fecha_ultima_venta) "
                + "VALUES (9003, 2, 9001, 100, 5, 600.00, 200, ?)", LocalDateTime.now().minusDays(100));
        // Fila necesaria para calcular el costo de la venta de la sucursal 2.
        jdbc.update("INSERT INTO inventario_sucursal (id, sucursal_id, producto_id, stock_actual, stock_minimo, "
                + "costo_promedio, stock_maximo, fecha_ultima_venta) "
                + "VALUES (9004, 2, 9002, 5, 0, 1200.00, 200, ?)", LocalDateTime.now().minusDays(1));

        // Sesión de caja y ventas.
        jdbc.update("INSERT INTO sesion_caja (id, sucursal_id, usuario_cajero_id, numero_caja, fecha_apertura, "
                + "monto_inicial, efectivo_sistema, digital_sistema) "
                + "VALUES (9001, 1, ?, 'CAJA-01', ?, 0, 0, 0)", adminId, LocalDateTime.of(2026, 1, 10, 8, 0));

        jdbc.update("INSERT INTO venta (id, numero_factura, sucursal_id, sesion_caja_id, usuario_cajero_id, "
                + "fecha_hora, subtotal, total_impuestos, total) "
                + "VALUES (9001, 'FAC-01-000001', 1, 9001, ?, ?, 1000.00, 190.00, 1190.00)",
                adminId, LocalDateTime.of(2026, 1, 10, 10, 0));
        jdbc.update("INSERT INTO venta (id, numero_factura, sucursal_id, sesion_caja_id, usuario_cajero_id, "
                + "fecha_hora, subtotal, total_impuestos, total) "
                + "VALUES (9002, 'FAC-02-000001', 2, 9001, ?, ?, 2000.00, 380.00, 2380.00)",
                adminId, LocalDateTime.of(2026, 1, 11, 11, 0));

        jdbc.update("INSERT INTO detalle_venta (id, venta_id, producto_id, cantidad, precio_unitario, "
                + "porcentaje_impuesto, subtotal) VALUES (9001, 9001, 9001, 1, 1190.00, 19.00, 1190.00)");
        jdbc.update("INSERT INTO detalle_venta (id, venta_id, producto_id, cantidad, precio_unitario, "
                + "porcentaje_impuesto, subtotal) VALUES (9002, 9002, 9002, 1, 2380.00, 19.00, 2380.00)");

        // Proveedores y órdenes de compra para el KPI 6.
        jdbc.update("INSERT INTO proveedor (id, nit, razon_social) VALUES (9001, 'NIT-9001', 'Proveedor Uno')");
        jdbc.update("INSERT INTO proveedor (id, nit, razon_social) VALUES (9002, 'NIT-9002', 'Proveedor Dos')");

        // A tiempo (completa), tarde (completa) y parcial a tiempo.
        jdbc.update("INSERT INTO orden_compra (id, codigo_orden, proveedor_id, sucursal_destino_id, "
                + "usuario_comprador_id, fecha_emision, fecha_entrega_estimada, fecha_entrega_real, estado) "
                + "VALUES (9001, 'OC-900001', 9001, 1, ?, ?, DATE '2026-01-08', ?, 'RECIBIDA_COMPLETA')",
                adminId, LocalDateTime.of(2026, 1, 5, 8, 0), LocalDateTime.of(2026, 1, 7, 8, 0));
        jdbc.update("INSERT INTO orden_compra (id, codigo_orden, proveedor_id, sucursal_destino_id, "
                + "usuario_comprador_id, fecha_emision, fecha_entrega_estimada, fecha_entrega_real, estado) "
                + "VALUES (9002, 'OC-900002', 9001, 1, ?, ?, DATE '2026-01-08', ?, 'RECIBIDA_COMPLETA')",
                adminId, LocalDateTime.of(2026, 1, 5, 8, 0), LocalDateTime.of(2026, 1, 10, 8, 0));
        jdbc.update("INSERT INTO orden_compra (id, codigo_orden, proveedor_id, sucursal_destino_id, "
                + "usuario_comprador_id, fecha_emision, fecha_entrega_estimada, fecha_entrega_real, estado) "
                + "VALUES (9003, 'OC-900003', 9002, 1, ?, ?, DATE '2026-01-08', ?, 'RECIBIDA_PARCIAL')",
                adminId, LocalDateTime.of(2026, 1, 5, 8, 0), LocalDateTime.of(2026, 1, 6, 8, 0));

        jdbc.update("INSERT INTO detalle_orden_compra (id, orden_compra_id, producto_id, cantidad_solicitada, "
                + "cantidad_recibida, costo_unitario) VALUES (9001, 9001, 9001, 10, 10, 500.00)");
        jdbc.update("INSERT INTO detalle_orden_compra (id, orden_compra_id, producto_id, cantidad_solicitada, "
                + "cantidad_recibida, costo_unitario) VALUES (9002, 9002, 9002, 10, 10, 1000.00)");
        jdbc.update("INSERT INTO detalle_orden_compra (id, orden_compra_id, producto_id, cantidad_solicitada, "
                + "cantidad_recibida, costo_unitario) VALUES (9003, 9003, 9002, 10, 5, 1000.00)");
    }

    // ------------------------------------------------------------------
    // KPIs
    // ------------------------------------------------------------------

    @Test
    void calculaLosSeisKpisConLosMismosFiltros() {
        DashboardResponse dashboard = analiticaService.dashboard(
                DESDE, HASTA, null, null, null, 30);

        assertEquals(0, new BigDecimal("3000.00").compareTo(dashboard.ventas().total()));
        assertEquals(2, dashboard.ventas().facturas());
        // El gráfico conserva las 4 sucursales aunque no todas tengan ventas.
        assertEquals(4, dashboard.ventas().porSucursal().size());
        assertEquals(0, new BigDecimal("1000.00").compareTo(dashboard.ventas().porSucursal().stream()
                .filter(s -> s.sucursalId() == 1L).findFirst().orElseThrow().total()));
        assertEquals(0, new BigDecimal("2000.00").compareTo(dashboard.ventas().porSucursal().stream()
                .filter(s -> s.sucursalId() == 2L).findFirst().orElseThrow().total()));

        assertEquals(0, new BigDecimal("1500.00").compareTo(dashboard.ticketPromedio().valor()));
        assertEquals(2, dashboard.ticketPromedio().tendencia().size());

        assertEquals(0, new BigDecimal("25.00").compareTo(dashboard.agotamiento().porcentaje()));
        assertEquals("ROJO", dashboard.agotamiento().alerta());
        assertEquals(4, dashboard.agotamiento().totalProductos());
        assertEquals(1, dashboard.agotamiento().productosEnRiesgo());
        assertEquals(1, dashboard.agotamiento().topRiesgo().size());

        assertEquals(0, new BigDecimal("120000.00").compareTo(dashboard.bajaRotacion().capitalInmovilizado()));
        assertEquals(2, dashboard.bajaRotacion().productosSinRotacion());

        assertEquals(0, new BigDecimal("3000.00").compareTo(dashboard.margen().ventasBase()));
        assertEquals(0, new BigDecimal("1800.00").compareTo(dashboard.margen().costoVentas()));
        assertEquals(0, new BigDecimal("40.00").compareTo(dashboard.margen().porcentaje()));

        assertEquals(3, dashboard.proveedores().ordenesRecibidas());
        assertEquals(1, dashboard.proveedores().ordenesATiempo());
        assertEquals(0, new BigDecimal("33.33").compareTo(dashboard.proveedores().cumplimiento()));
        assertEquals(2, dashboard.proveedores().porProveedor().size());
    }

    @Test
    void filtraPorSucursalYCategoria() {
        DashboardResponse soloSucursal = analiticaService.dashboard(DESDE, HASTA, 1L, null, null, 30);
        assertEquals(0, new BigDecimal("1000.00").compareTo(soloSucursal.ventas().total()));
        assertEquals(1, soloSucursal.ventas().facturas());
        assertEquals(0, new BigDecimal("50.00").compareTo(soloSucursal.agotamiento().porcentaje()));
        assertEquals(0, new BigDecimal("60000.00").compareTo(soloSucursal.bajaRotacion().capitalInmovilizado()));

        DashboardResponse soloCategoria = analiticaService.dashboard(DESDE, HASTA, null, 9002L, null, 30);
        assertEquals(0, new BigDecimal("2000.00").compareTo(soloCategoria.ventas().total()));
        assertEquals(1, soloCategoria.ventas().facturas());
        assertEquals(1, soloCategoria.margen().porCategoria().size());
        assertEquals(0, new BigDecimal("40.00").compareTo(soloCategoria.margen().porcentaje()));
    }

    // ------------------------------------------------------------------
    // RBAC y validación
    // ------------------------------------------------------------------

    @Test
    void endpointEsAccesibleParaGerenciaYRechazaOtrosRoles() throws Exception {
        String adminToken = login("admin", "admin123");

        mockMvc.perform(get("/api/analitica/dashboard")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("desde", DESDE.toString())
                        .param("hasta", HASTA.toString()))
                .andExpect(status().isOk());

        crearUsuario(adminToken, "Jefe Dash", "jefe_dash_h6", "JEFE_SUCURSAL", 1L);
        crearUsuario(adminToken, "Cajero Dash", "cajero_dash_h6", "CAJERO", 1L);

        mockMvc.perform(get("/api/analitica/dashboard")
                        .header("Authorization", "Bearer " + login("jefe_dash_h6", "password123")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/analitica/dashboard")
                        .header("Authorization", "Bearer " + login("cajero_dash_h6", "password123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rechazaRangoDeFechasInvalido() throws Exception {
        String adminToken = login("admin", "admin123");

        mockMvc.perform(get("/api/analitica/dashboard")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("desde", "2026-02-01")
                        .param("hasta", "2026-01-01"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private void crearUsuario(String adminToken, String nombre, String username, String rol, Long sucursalId)
            throws Exception {
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "%s",
                                  "nombreUsuario": "%s",
                                  "password": "password123",
                                  "rol": "%s",
                                  "sucursalId": %d
                                }
                                """.formatted(nombre, username, rol, sucursalId)))
                .andExpect(status().isCreated());
    }
}
