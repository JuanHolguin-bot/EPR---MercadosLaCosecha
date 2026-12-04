package com.lacosecha.erp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lacosecha.erp.model.entity.InventarioSucursal;
import com.lacosecha.erp.model.entity.OrdenCompra;
import com.lacosecha.erp.repository.InventarioSucursalRepository;
import com.lacosecha.erp.repository.OrdenCompraRepository;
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
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AbastecimientoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrdenCompraRepository ordenCompraRepository;

    @Autowired
    private InventarioSucursalRepository inventarioSucursalRepository;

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

    private void crearUsuario(String adminToken, String nombre, String username, String rol, Long sucursalId) throws Exception {
        String sucursalJson = sucursalId != null ? sucursalId.toString() : "null";
        mockMvc.perform(post("/api/usuarios")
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
                .andExpect(status().isCreated());
    }

    private Long crearCategoria(String token, String nombre) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s","descripcion":"Categoría de prueba"}
                                """.formatted(nombre)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long crearProducto(String token, String nombre, Long categoriaId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "%s",
                                  "descripcion": "Producto de prueba",
                                  "categoriaId": %d,
                                  "unidadMedida": "UND",
                                  "precioVenta": 4500.00,
                                  "perecedero": true
                                }
                                """.formatted(nombre, categoriaId)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long crearProveedor(String token, String nit, String razonSocial) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/proveedores")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nit": "%s",
                                  "razonSocial": "%s",
                                  "contactoNombre": "Ana Pérez",
                                  "telefono": "3001234567",
                                  "email": "contacto@proveedor.com"
                                }
                                """.formatted(nit, razonSocial)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private void asociarProducto(String token, Long proveedorId, Long productoId, String precio, int dias) throws Exception {
        mockMvc.perform(post("/api/proveedores/" + proveedorId + "/productos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productoId": %d,
                                  "precioCompra": %s,
                                  "tiempoEntregaPactadoDias": %d
                                }
                                """.formatted(productoId, precio, dias)))
                .andExpect(status().isCreated());
    }

    private MvcResult crearOrden(String token, Long proveedorId, long sucursalId,
                                 LocalDate fechaEntrega, Long productoId,
                                 String cantidad, String costo) throws Exception {
        return mockMvc.perform(post("/api/ordenes-compra")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "proveedorId": %d,
                                  "sucursalDestinoId": %d,
                                  "fechaEntregaEstimada": "%s",
                                  "detalles": [
                                    {
                                      "productoId": %d,
                                      "cantidadSolicitada": %s,
                                      "costoUnitario": %s
                                    }
                                  ]
                                }
                                """.formatted(proveedorId, sucursalId, fechaEntrega, productoId, cantidad, costo)))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private MvcResult recibirOrden(String token, Long ordenId, Long detalleId,
                                   String cantidad, String observaciones) throws Exception {
        return mockMvc.perform(post("/api/ordenes-compra/" + ordenId + "/recibir")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "observacionesRecepcion": "%s",
                                  "detalles": [
                                    {"detalleId": %d, "cantidadEntrega": %s}
                                  ]
                                }
                                """.formatted(observaciones, detalleId, cantidad)))
                .andExpect(status().isOk())
                .andReturn();
    }

    @Test
    void proveedoresYAsociacionesCrud() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Compras H4A", "compras_h4a", "JEFE_COMPRAS", null);
        crearUsuario(adminToken, "Jefe Centro H4A", "jefe_h4a", "JEFE_SUCURSAL", 1L);

        String comprasToken = login("compras_h4a", "password123");
        String jefeToken = login("jefe_h4a", "password123");

        // RBAC: JEFE_SUCURSAL no puede crear proveedores
        mockMvc.perform(post("/api/proveedores")
                        .header("Authorization", "Bearer " + jefeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nit":"900000000","razonSocial":"No permitido"}
                                """))
                .andExpect(status().isForbidden());

        Long proveedorId = crearProveedor(comprasToken, "900111222", "Distribuidora La Cosecha");

        // NIT duplicado
        mockMvc.perform(post("/api/proveedores")
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nit":"900111222","razonSocial":"Otra razón social"}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/proveedores")
                        .header("Authorization", "Bearer " + jefeToken)
                        .param("q", "Distribuidora"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nit", hasItem("900111222")));

        mockMvc.perform(put("/api/proveedores/" + proveedorId)
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nit": "900111222",
                                  "razonSocial": "Distribuidora La Cosecha Actualizada",
                                  "contactoNombre": "Carlos Ruiz",
                                  "telefono": "3019998877",
                                  "email": "carlos@proveedor.com"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razonSocial").value("Distribuidora La Cosecha Actualizada"));

        Long categoriaId = crearCategoria(comprasToken, "Abarrotes H4A");
        Long productoId = crearProducto(comprasToken, "Arroz H4A", categoriaId);
        asociarProducto(comprasToken, proveedorId, productoId, "1800.00", 4);

        // Asociación duplicada
        mockMvc.perform(post("/api/proveedores/" + proveedorId + "/productos")
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productoId": %d, "precioCompra": 1900.00, "tiempoEntregaPactadoDias": 2}
                                """.formatted(productoId)))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/proveedores/" + proveedorId + "/productos/" + productoId)
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productoId": %d, "precioCompra": 2100.00, "tiempoEntregaPactadoDias": 6}
                                """.formatted(productoId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precioCompra").value(2100.00));

        mockMvc.perform(get("/api/proveedores/" + proveedorId + "/productos")
                        .header("Authorization", "Bearer " + jefeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].productoNombre", hasItem("Arroz H4A")));

        mockMvc.perform(delete("/api/proveedores/" + proveedorId + "/productos/" + productoId)
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/proveedores/" + proveedorId)
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void ordenCompraRecepcionParcialYCompleta() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Compras H4B", "compras_h4b", "JEFE_COMPRAS", null);
        crearUsuario(adminToken, "Jefe Centro H4B", "jefe_h4b", "JEFE_SUCURSAL", 1L);

        String comprasToken = login("compras_h4b", "password123");
        String jefeToken = login("jefe_h4b", "password123");

        Long categoriaId = crearCategoria(comprasToken, "Lácteos H4B");
        Long productoId = crearProducto(comprasToken, "Leche H4B", categoriaId);
        Long proveedorId = crearProveedor(comprasToken, "900222333", "Lácteos del Valle");
        asociarProducto(comprasToken, proveedorId, productoId, "2000.00", 3);

        // Inventario inicial: 10 unidades a costo 1000
        mockMvc.perform(put("/api/inventario/parametros")
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sucursalId": 1,
                                  "productoId": %d,
                                  "stockMinimo": 0,
                                  "stockMaximo": 100,
                                  "costoPromedio": 1000.00,
                                  "stockActual": 10
                                }
                                """.formatted(productoId)))
                .andExpect(status().isOk());

        MvcResult creada = crearOrden(comprasToken, proveedorId, 1L,
                LocalDate.now().plusDays(3), productoId, "20.000", "2000.00");

        JsonNode ordenJson = objectMapper.readTree(creada.getResponse().getContentAsString());
        Long ordenId = ordenJson.get("id").asLong();
        Long detalleId = ordenJson.get("detalles").get(0).get("id").asLong();

        assertEquals("BORRADOR", ordenJson.get("estado").asText());
        org.junit.jupiter.api.Assertions.assertTrue(
                ordenJson.get("codigoOrden").asText().matches("OC-\\d{6}"));

        mockMvc.perform(post("/api/ordenes-compra/" + ordenId + "/enviar")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADA"));

        // Primera recepción parcial: 8 unidades
        recibirOrden(jefeToken, ordenId, detalleId, "8.000", "Primera entrega")
                .getResponse();

        mockMvc.perform(get("/api/ordenes-compra/" + ordenId)
                        .header("Authorization", "Bearer " + jefeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECIBIDA_PARCIAL"))
                .andExpect(jsonPath("$.detalles[0].cantidadRecibida").value(8.0))
                .andExpect(jsonPath("$.fechaEntregaReal", notNullValue()));

        InventarioSucursal inventario = inventarioSucursalRepository
                .findBySucursalIdAndProductoId(1L, productoId)
                .orElseThrow();
        assertEquals(0, new BigDecimal("18.000").compareTo(inventario.getStockActual()));
        assertEquals(0, new BigDecimal("1444.44").compareTo(inventario.getCostoPromedio()));

        mockMvc.perform(get("/api/inventario/movimientos")
                        .header("Authorization", "Bearer " + comprasToken)
                        .param("inventarioSucursalId", inventario.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoMovimiento", hasItem("ENTRADA_COMPRA")));

        // Segunda recepción: completa las 12 unidades pendientes
        recibirOrden(jefeToken, ordenId, detalleId, "12.000", "Segunda entrega");

        mockMvc.perform(get("/api/ordenes-compra/" + ordenId)
                        .header("Authorization", "Bearer " + jefeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECIBIDA_COMPLETA"))
                .andExpect(jsonPath("$.detalles[0].cantidadRecibida").value(20.0))
                .andExpect(jsonPath("$.observacionesRecepcion", containsString("Primera entrega")))
                .andExpect(jsonPath("$.observacionesRecepcion", containsString("Segunda entrega")));

        InventarioSucursal actualizado = inventarioSucursalRepository
                .findBySucursalIdAndProductoId(1L, productoId)
                .orElseThrow();
        assertEquals(0, new BigDecimal("30.000").compareTo(actualizado.getStockActual()));
        assertEquals(0, new BigDecimal("1666.66").compareTo(actualizado.getCostoPromedio()));
    }

    @Test
    void recepcionRbacYTransicionesInvalidas() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Compras H4C", "compras_h4c", "JEFE_COMPRAS", null);
        crearUsuario(adminToken, "Jefe Centro H4C", "jefe_h4c", "JEFE_SUCURSAL", 1L);
        crearUsuario(adminToken, "Jefe Laureles H4C", "jefe_l4c", "JEFE_SUCURSAL", 2L);

        String comprasToken = login("compras_h4c", "password123");
        String jefeCentroToken = login("jefe_h4c", "password123");
        String jefeLaurelesToken = login("jefe_l4c", "password123");

        Long categoriaId = crearCategoria(comprasToken, "Bebidas H4C");
        Long productoId = crearProducto(comprasToken, "Jugo H4C", categoriaId);
        Long proveedorId = crearProveedor(comprasToken, "900333444", "Bebidas Andinas");
        asociarProducto(comprasToken, proveedorId, productoId, "1500.00", 2);

        MvcResult creada = crearOrden(comprasToken, proveedorId, 1L,
                LocalDate.now().plusDays(2), productoId, "10.000", "1500.00");
        JsonNode ordenJson = objectMapper.readTree(creada.getResponse().getContentAsString());
        Long ordenId = ordenJson.get("id").asLong();
        Long detalleId = ordenJson.get("detalles").get(0).get("id").asLong();

        mockMvc.perform(post("/api/ordenes-compra/" + ordenId + "/enviar")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk());

        // JEFE_SUCURSAL de otra sede no puede recibir
        mockMvc.perform(post("/api/ordenes-compra/" + ordenId + "/recibir")
                        .header("Authorization", "Bearer " + jefeLaurelesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"detalles": [{"detalleId": %d, "cantidadEntrega": 1.000}]}
                                """.formatted(detalleId)))
                .andExpect(status().isForbidden());

        // JEFE_COMPRAS no puede recibir
        mockMvc.perform(post("/api/ordenes-compra/" + ordenId + "/recibir")
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"detalles": [{"detalleId": %d, "cantidadEntrega": 1.000}]}
                                """.formatted(detalleId)))
                .andExpect(status().isForbidden());

        // Cancelar una orden ENVIADA
        mockMvc.perform(post("/api/ordenes-compra/" + ordenId + "/cancelar")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        // No se puede recibir una orden cancelada
        mockMvc.perform(post("/api/ordenes-compra/" + ordenId + "/recibir")
                        .header("Authorization", "Bearer " + jefeCentroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"detalles": [{"detalleId": %d, "cantidadEntrega": 1.000}]}
                                """.formatted(detalleId)))
                .andExpect(status().isBadRequest());

        // JEFE_SUCURSAL no puede crear órdenes
        mockMvc.perform(post("/api/ordenes-compra")
                        .header("Authorization", "Bearer " + jefeCentroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "proveedorId": %d,
                                  "sucursalDestinoId": 1,
                                  "fechaEntregaEstimada": "%s",
                                  "detalles": [{"productoId": %d, "cantidadSolicitada": 1.000}]
                                }
                                """.formatted(proveedorId, LocalDate.now().plusDays(1), productoId)))
                .andExpect(status().isForbidden());

        // Segunda orden: recibida completa y luego no se puede cancelar
        MvcResult creada2 = crearOrden(comprasToken, proveedorId, 1L,
                LocalDate.now().plusDays(2), productoId, "5.000", "1500.00");
        JsonNode ordenJson2 = objectMapper.readTree(creada2.getResponse().getContentAsString());
        Long ordenId2 = ordenJson2.get("id").asLong();
        Long detalleId2 = ordenJson2.get("detalles").get(0).get("id").asLong();

        mockMvc.perform(post("/api/ordenes-compra/" + ordenId2 + "/enviar")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk());

        recibirOrden(jefeCentroToken, ordenId2, detalleId2, "5.000", "Entrega completa");

        mockMvc.perform(post("/api/ordenes-compra/" + ordenId2 + "/cancelar")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void retrasadaYAlcanceDeListado() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Compras H4D", "compras_h4d", "JEFE_COMPRAS", null);
        crearUsuario(adminToken, "Jefe Centro H4D", "jefe_h4d", "JEFE_SUCURSAL", 1L);

        String comprasToken = login("compras_h4d", "password123");
        String jefeCentroToken = login("jefe_h4d", "password123");

        Long categoriaId = crearCategoria(comprasToken, "Cuidado H4D");
        Long productoId = crearProducto(comprasToken, "Detergente H4D", categoriaId);
        Long proveedorId = crearProveedor(comprasToken, "900444555", "Aseo Total");
        asociarProducto(comprasToken, proveedorId, productoId, "3200.00", 5);

        MvcResult creada = crearOrden(comprasToken, proveedorId, 1L,
                LocalDate.now(), productoId, "7.000", "3200.00");
        Long ordenId = objectMapper.readTree(creada.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/ordenes-compra/" + ordenId + "/enviar")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk());

        OrdenCompra orden = ordenCompraRepository.findById(ordenId).orElseThrow();
        orden.setFechaEntregaEstimada(LocalDate.now().minusDays(2));
        ordenCompraRepository.saveAndFlush(orden);

        mockMvc.perform(get("/api/ordenes-compra")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].estado", hasItem("RETRASADA")));

        mockMvc.perform(get("/api/ordenes-compra")
                        .header("Authorization", "Bearer " + comprasToken)
                        .param("estado", "RETRASADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Orden destino Laureles para verificar el alcance por sucursal
        MvcResult creada2 = crearOrden(comprasToken, proveedorId, 2L,
                LocalDate.now().plusDays(4), productoId, "3.000", "3200.00");
        Long ordenId2 = objectMapper.readTree(creada2.getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(post("/api/ordenes-compra/" + ordenId2 + "/enviar")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/ordenes-compra")
                        .header("Authorization", "Bearer " + jefeCentroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[*].sucursalDestinoId", everyItem(is(1))));

        // GERENCIA ve todas
        mockMvc.perform(get("/api/ordenes-compra")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
