package com.lacosecha.erp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lacosecha.erp.model.entity.InventarioSucursal;
import com.lacosecha.erp.repository.InventarioSucursalRepository;
import com.lacosecha.erp.repository.VentaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PosIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InventarioSucursalRepository inventarioSucursalRepository;

    @Autowired
    private VentaRepository ventaRepository;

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

    private Long crearUsuario(String adminToken, String nombre, String username, String rol, Long sucursalId)
            throws Exception {
        String sucursalJson = sucursalId != null ? sucursalId.toString() : "null";
        MvcResult result = mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "%s",
                                  "nombreUsuario": "%s",
                                  "password": "password123",
                                  "rol": "%s",
                                  "sucursalId": %s
                                }
                                """.formatted(nombre, username, rol, sucursalJson)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long crearCategoria(String token, String nombre) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s","descripcion":"Categoría de prueba POS"}
                                """.formatted(nombre)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long crearProducto(String token, String nombre, Long categoriaId, String precio) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "%s",
                                  "descripcion": "Producto de prueba POS",
                                  "categoriaId": %d,
                                  "unidadMedida": "UND",
                                  "precioVenta": %s,
                                  "perecedero": false
                                }
                                """.formatted(nombre, categoriaId, precio)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private void configurarInventario(String token, long sucursalId, Long productoId, String stock)
            throws Exception {
        mockMvc.perform(put("/api/inventario/parametros")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sucursalId": %d,
                                  "productoId": %d,
                                  "stockMinimo": 0,
                                  "stockMaximo": 100,
                                  "costoPromedio": 3000.00,
                                  "stockActual": %s
                                }
                                """.formatted(sucursalId, productoId, stock)))
                .andExpect(status().isOk());
    }

    private MvcResult abrirCaja(String token, String numeroCaja, String montoInicial, int estadoEsperado)
            throws Exception {
        return mockMvc.perform(post("/api/sesiones-caja")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCaja":"%s","montoInicial":%s}
                                """.formatted(numeroCaja, montoInicial)))
                .andExpect(status().is(estadoEsperado))
                .andReturn();
    }

    private MvcResult vender(String token, Long productoId, String cantidad, String metodoPago,
                             Long clienteId, int estadoEsperado) throws Exception {
        String clienteJson = clienteId != null ? clienteId.toString() : "null";
        return mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "clienteId": %s,
                                  "metodoPago": "%s",
                                  "items": [
                                    {"productoId": %d, "cantidad": %s}
                                  ]
                                }
                                """.formatted(clienteJson, metodoPago, productoId, cantidad)))
                .andExpect(status().is(estadoEsperado))
                .andReturn();
    }

    private void prepararCajero(String adminToken, String sufijo, long sucursalId) throws Exception {
        crearUsuario(adminToken, "Cajero " + sufijo, "cajero_" + sufijo, "CAJERO", sucursalId);
    }

    private String prepararCatalogo(String adminToken, String sufijo, long sucursalId, String stock)
            throws Exception {
        crearUsuario(adminToken, "Compras " + sufijo, "compras_" + sufijo, "JEFE_COMPRAS", null);
        String comprasToken = login("compras_" + sufijo, "password123");

        Long categoriaId = crearCategoria(comprasToken, "Categoría " + sufijo);
        Long productoId = crearProducto(comprasToken, "Producto " + sufijo, categoriaId, "4500.00");
        configurarInventario(comprasToken, sucursalId, productoId, stock);
        return productoId.toString();
    }

    // ------------------------------------------------------------------
    // Pruebas
    // ------------------------------------------------------------------

    @Test
    void abreCajaYEvitaSesionesDuplicadas() throws Exception {
        String adminToken = login("admin", "admin123");
        prepararCajero(adminToken, "h5a", 1L);
        String cajeroToken = login("cajero_h5a", "password123");

        abrirCaja(cajeroToken, "CAJA-01", "50000.00", 201)
                .getResponse();

        mockMvc.perform(get("/api/sesiones-caja/actual")
                        .header("Authorization", "Bearer " + cajeroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.numeroCaja").value("CAJA-01"))
                .andExpect(jsonPath("$.efectivoSistema").value(0.00));

        // Mismo cajero no puede abrir otra sesión
        abrirCaja(cajeroToken, "CAJA-02", "10000.00", 409);

        // Caja ya abierta en la sucursal
        prepararCajero(adminToken, "h5a2", 1L);
        String otroCajeroToken = login("cajero_h5a2", "password123");
        abrirCaja(otroCajeroToken, "CAJA-01", "10000.00", 409);
    }

    @Test
    void ventaDescuentaStockYGeneraFacturaConIva() throws Exception {
        String adminToken = login("admin", "admin123");
        prepararCajero(adminToken, "h5b", 1L);
        Long productoId = Long.valueOf(prepararCatalogo(adminToken, "h5b", 1L, "10"));

        String cajeroToken = login("cajero_h5b", "password123");
        abrirCaja(cajeroToken, "CAJA-01", "50000.00", 201);

        MvcResult venta = vender(cajeroToken, productoId, "2.000", "EFECTIVO", null, 201);
        JsonNode ventaJson = objectMapper.readTree(venta.getResponse().getContentAsString());

        assertEquals("FAC-01-000001", ventaJson.get("numeroFactura").asText());
        assertEquals(0, new BigDecimal("7563.03").compareTo(ventaJson.get("subtotal").decimalValue()));
        assertEquals(0, new BigDecimal("1436.97").compareTo(ventaJson.get("totalImpuestos").decimalValue()));
        assertEquals(0, new BigDecimal("9000.00").compareTo(ventaJson.get("total").decimalValue()));
        assertEquals(0, new BigDecimal("9000.00")
                .compareTo(ventaJson.get("pagos").get(0).get("monto").decimalValue()));
        assertEquals("APROBADO", ventaJson.get("pagos").get(0).get("estado").asText());
        assertEquals(1, ventaJson.get("detalles").size());

        InventarioSucursal inventario = inventarioSucursalRepository
                .findBySucursalIdAndProductoId(1L, productoId)
                .orElseThrow();
        assertEquals(0, new BigDecimal("8.000").compareTo(inventario.getStockActual()));
        org.junit.jupiter.api.Assertions.assertNotNull(inventario.getFechaUltimaVenta());

        mockMvc.perform(get("/api/inventario/movimientos")
                        .header("Authorization", "Bearer " + login("compras_h5b", "password123"))
                        .param("inventarioSucursalId", inventario.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoMovimiento", hasItem("SALIDA_VENTA")));

        Long ventaId = ventaJson.get("id").asLong();
        mockMvc.perform(get("/api/ventas/" + ventaId)
                        .header("Authorization", "Bearer " + cajeroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroFactura").value("FAC-01-000001"))
                .andExpect(jsonPath("$.detalles[0].productoId").value(productoId));
    }

    @Test
    void consecutivoEsIndependientePorSucursal() throws Exception {
        String adminToken = login("admin", "admin123");
        prepararCajero(adminToken, "h5c1", 1L);
        prepararCajero(adminToken, "h5c2", 2L);
        Long productoId = Long.valueOf(prepararCatalogo(adminToken, "h5c", 1L, "10"));
        configurarInventario(login("compras_h5c", "password123"), 2L, productoId, "10");

        String cajero1 = login("cajero_h5c1", "password123");
        String cajero2 = login("cajero_h5c2", "password123");

        abrirCaja(cajero1, "CAJA-01", "0.00", 201);
        abrirCaja(cajero2, "CAJA-02", "0.00", 201);

        vender(cajero1, productoId, "1.000", "EFECTIVO", null, 201);
        JsonNode segunda = objectMapper.readTree(
                vender(cajero1, productoId, "1.000", "EFECTIVO", null, 201)
                        .getResponse().getContentAsString());
        JsonNode otraSucursal = objectMapper.readTree(
                vender(cajero2, productoId, "1.000", "EFECTIVO", null, 201)
                        .getResponse().getContentAsString());

        assertEquals("FAC-01-000002", segunda.get("numeroFactura").asText());
        assertEquals("FAC-02-000001", otraSucursal.get("numeroFactura").asText());
    }

    @Test
    void rechazaVentaSinSesionYConStockInsuficiente() throws Exception {
        String adminToken = login("admin", "admin123");
        prepararCajero(adminToken, "h5d", 1L);
        Long productoId = Long.valueOf(prepararCatalogo(adminToken, "h5d", 1L, "1"));

        String cajeroToken = login("cajero_h5d", "password123");

        vender(cajeroToken, productoId, "1.000", "EFECTIVO", null, 400);

        abrirCaja(cajeroToken, "CAJA-01", "0.00", 201);
        vender(cajeroToken, productoId, "2.000", "EFECTIVO", null, 400);

        assertEquals(0, ventaRepository.count());
        InventarioSucursal inventario = inventarioSucursalRepository
                .findBySucursalIdAndProductoId(1L, productoId)
                .orElseThrow();
        assertEquals(0, new BigDecimal("1.000").compareTo(inventario.getStockActual()));
    }

    @Test
    void cierreDeCajaCalculaCuadre() throws Exception {
        String adminToken = login("admin", "admin123");
        prepararCajero(adminToken, "h5e", 1L);
        Long productoId = Long.valueOf(prepararCatalogo(adminToken, "h5e", 1L, "10"));

        String cajeroToken = login("cajero_h5e", "password123");
        abrirCaja(cajeroToken, "CAJA-01", "50000.00", 201);
        vender(cajeroToken, productoId, "2.000", "EFECTIVO", null, 201);

        Long sesionId = objectMapper.readTree(
                mockMvc.perform(get("/api/sesiones-caja/actual")
                                .header("Authorization", "Bearer " + cajeroToken))
                        .andReturn().getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(post("/api/sesiones-caja/" + sesionId + "/cerrar")
                        .header("Authorization", "Bearer " + cajeroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"efectivoDeclarado": 58000.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.efectivoSistema").value(59000.00))
                .andExpect(jsonPath("$.digitalSistema").value(0.00))
                .andExpect(jsonPath("$.diferencia").value(-1000.00))
                .andExpect(jsonPath("$.cantidadVentas").value(1))
                .andExpect(jsonPath("$.totalVentas").value(9000.00))
                .andExpect(jsonPath("$.fechaCierre", notNullValue()));

        mockMvc.perform(get("/api/sesiones-caja/actual")
                        .header("Authorization", "Bearer " + cajeroToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void pagoDigitalClienteYCuadre() throws Exception {
        String adminToken = login("admin", "admin123");
        prepararCajero(adminToken, "h5f", 1L);
        Long productoId = Long.valueOf(prepararCatalogo(adminToken, "h5f", 1L, "10"));

        String cajeroToken = login("cajero_h5f", "password123");
        abrirCaja(cajeroToken, "CAJA-01", "10000.00", 201);

        MvcResult cliente = mockMvc.perform(post("/api/clientes")
                        .header("Authorization", "Bearer " + cajeroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoDocumento": "CC",
                                  "numeroDocumento": "1010101010",
                                  "nombre": "Cliente POS H5F",
                                  "telefono": "3001112233"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long clienteId = objectMapper.readTree(cliente.getResponse().getContentAsString()).get("id").asLong();

        vender(cajeroToken, productoId, "2.000", "TARJETA", clienteId, 201);

        mockMvc.perform(get("/api/clientes/" + clienteId)
                        .header("Authorization", "Bearer " + cajeroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fechaPrimerVenta", notNullValue()));

        Long sesionId = objectMapper.readTree(
                mockMvc.perform(get("/api/sesiones-caja/actual")
                                .header("Authorization", "Bearer " + cajeroToken))
                        .andReturn().getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(post("/api/sesiones-caja/" + sesionId + "/cerrar")
                        .header("Authorization", "Bearer " + cajeroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"efectivoDeclarado": 10000.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.efectivoSistema").value(10000.00))
                .andExpect(jsonPath("$.digitalSistema").value(9000.00))
                .andExpect(jsonPath("$.diferencia").value(0.00));
    }

    @Test
    void rbacDeJefeSucursalEnElPos() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Jefe POS H5G", "jefe_h5g", "JEFE_SUCURSAL", 1L);
        String jefeToken = login("jefe_h5g", "password123");

        mockMvc.perform(post("/api/sesiones-caja")
                        .header("Authorization", "Bearer " + jefeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"numeroCaja":"CAJA-01","montoInicial":0.00}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/ventas")
                        .header("Authorization", "Bearer " + jefeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"metodoPago":"EFECTIVO","items":[{"productoId":1,"cantidad":1.000}]}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/pos/productos")
                        .header("Authorization", "Bearer " + jefeToken))
                .andExpect(status().isForbidden());

        // Lectura permitida para su sucursal
        mockMvc.perform(get("/api/ventas")
                        .header("Authorization", "Bearer " + jefeToken))
                .andExpect(status().isOk());
    }

    @Test
    void busquedaYLimiteDeHistoriales() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Cajero h5h", "cajero_h5h", "CAJERO", 1L);
        Long productoId = Long.valueOf(prepararCatalogo(adminToken, "h5h", 1L, "10"));
        String cajeroToken = login("cajero_h5h", "password123");
        abrirCaja(cajeroToken, "CAJA-01", "50000.00", 201);
        vender(cajeroToken, productoId, "1.000", "EFECTIVO", null, 201);

        // Búsqueda server-side por nombre del cajero (aunque la tabla cargue un límite)
        mockMvc.perform(get("/api/ventas")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("q", "h5h"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cajeroNombre").value("Cajero h5h"));

        mockMvc.perform(get("/api/ventas")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("q", "no-existe-zz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Búsqueda de movimientos por producto y límite aplicado en SQL
        mockMvc.perform(get("/api/inventario/movimientos")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("q", "Producto h5h"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoMovimiento", hasItem("SALIDA_VENTA")));

        mockMvc.perform(get("/api/inventario/movimientos")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("limite", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
