package com.lacosecha.erp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lacosecha.erp.model.entity.InventarioSucursal;
import com.lacosecha.erp.repository.InventarioSucursalRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class InventarioYTrasladosIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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

    @Test
    void catalogoRbacAndCrud() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Compras", "compras_u1", "JEFE_COMPRAS", null);
        crearUsuario(adminToken, "Jefe Centro", "jefe_c1", "JEFE_SUCURSAL", 1L);

        String comprasToken = login("compras_u1", "password123");
        String jefeCentroToken = login("jefe_c1", "password123");

        // JEFE_SUCURSAL no puede crear categorías ni productos
        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", "Bearer " + jefeCentroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"NoPermitido","descripcion":"x"}
                                """))
                .andExpect(status().isForbidden());

        Long catId = crearCategoria(comprasToken, "Lácteos Test");
        Long prodId = crearProducto(comprasToken, "Leche Entera 1L", catId);

        mockMvc.perform(put("/api/productos/" + prodId)
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Leche Entera 1L Actualizada",
                                  "descripcion": "UHT",
                                  "categoriaId": %d,
                                  "unidadMedida": "L",
                                  "precioVenta": 4800.00,
                                  "perecedero": true
                                }
                                """.formatted(catId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Leche Entera 1L Actualizada"));

        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + jefeCentroToken)
                        .param("categoriaId", catId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre", hasItem("Leche Entera 1L Actualizada")));
    }

    @Test
    void inventarioAjustesInmutablesYAlertas() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Compras", "compras_u2", "JEFE_COMPRAS", null);
        crearUsuario(adminToken, "Jefe Centro", "jefe_c2", "JEFE_SUCURSAL", 1L);
        crearUsuario(adminToken, "Jefe Laureles", "jefe_l2", "JEFE_SUCURSAL", 2L);

        String comprasToken = login("compras_u2", "password123");
        String jefeCentroToken = login("jefe_c2", "password123");
        String jefeLaurelesToken = login("jefe_l2", "password123");

        Long catId = crearCategoria(comprasToken, "Abarrotes Test");
        Long prodId = crearProducto(comprasToken, "Arroz 1Kg", catId);

        // Configurar inventario con sobrestock inicial (50 > max 40)
        MvcResult invRes = mockMvc.perform(put("/api/inventario/parametros")
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sucursalId": 1,
                                  "productoId": %d,
                                  "stockMinimo": 10.000,
                                  "stockMaximo": 40.000,
                                  "costoPromedio": 3000.00,
                                  "stockActual": 50.000
                                }
                                """.formatted(prodId)))
                .andExpect(status().isOk())
                .andReturn();
        Long invId = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("id").asLong();

        // Alerta de SOBRESTOCK visible para GERENCIA
        mockMvc.perform(get("/api/inventario/alertas")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("sucursalId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoAlerta", hasItem("SOBRESTOCK")));

        // JEFE_SUCURSAL de otra sede no puede ajustar Centro
        mockMvc.perform(post("/api/inventario/ajustes")
                        .header("Authorization", "Bearer " + jefeLaurelesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inventarioSucursalId": %d,
                                  "tipoMovimiento": "MERMA",
                                  "cantidad": 5.000,
                                  "motivo": "Intento externo"
                                }
                                """.formatted(invId)))
                .andExpect(status().isForbidden());

        // JEFE_SUCURSAL Centro registra MERMA de 42 -> queda en 8 (<= stockMinimo 10)
        mockMvc.perform(post("/api/inventario/ajustes")
                        .header("Authorization", "Bearer " + jefeCentroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inventarioSucursalId": %d,
                                  "tipoMovimiento": "MERMA",
                                  "cantidad": 42.000,
                                  "motivo": "Empaques averiados"
                                }
                                """.formatted(invId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoMovimiento").value("MERMA"))
                .andExpect(jsonPath("$.stockAnterior").value(50.0))
                .andExpect(jsonPath("$.stockNuevo").value(8.0));

        // Simular fechaUltimaVenta antigua (> 30 días) para verificar BAJA_ROTACION además de STOCK_MINIMO
        InventarioSucursal invEntity = inventarioSucursalRepository.findById(invId).orElseThrow();
        invEntity.setFechaUltimaVenta(LocalDateTime.now().minusDays(45));
        inventarioSucursalRepository.save(invEntity);

        mockMvc.perform(get("/api/inventario/alertas")
                        .header("Authorization", "Bearer " + jefeCentroToken)
                        .param("diasSinMovimiento", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoAlerta", hasItem("STOCK_MINIMO")))
                .andExpect(jsonPath("$[*].tipoAlerta", hasItem("BAJA_ROTACION")));
    }

    @Test
    void trasladoFlujoCompletoEntreSucursales() throws Exception {
        String adminToken = login("admin", "admin123");
        crearUsuario(adminToken, "Compras", "compras_u3", "JEFE_COMPRAS", null);
        crearUsuario(adminToken, "Jefe Centro", "jefe_c3", "JEFE_SUCURSAL", 1L);
        crearUsuario(adminToken, "Jefe Laureles", "jefe_l3", "JEFE_SUCURSAL", 2L);

        String comprasToken = login("compras_u3", "password123");
        String jefeCentroToken = login("jefe_c3", "password123");
        String jefeLaurelesToken = login("jefe_l3", "password123");

        Long catId = crearCategoria(comprasToken, "Bebidas Test");
        Long prodId = crearProducto(comprasToken, "Jugo Natural 1L", catId);

        // Inventario inicial en Centro (sucursal 1) con 30 unidades
        mockMvc.perform(put("/api/inventario/parametros")
                        .header("Authorization", "Bearer " + comprasToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sucursalId": 1,
                                  "productoId": %d,
                                  "stockMinimo": 5.000,
                                  "stockMaximo": 50.000,
                                  "costoPromedio": 2500.00,
                                  "stockActual": 30.000
                                }
                                """.formatted(prodId)))
                .andExpect(status().isOk());

        // 1. JEFE_SUCURSAL Laureles (2) solicita 15 unidades desde Centro (1)
        MvcResult solRes = mockMvc.perform(post("/api/traslados")
                        .header("Authorization", "Bearer " + jefeLaurelesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sucursalOrigenId": 1,
                                  "detalles": [{"productoId": %d, "cantidadSolicitada": 15.000}]
                                }
                                """.formatted(prodId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("SOLICITADO"))
                .andReturn();

        JsonNode solJson = objectMapper.readTree(solRes.getResponse().getContentAsString());
        Long trasladoId = solJson.get("id").asLong();
        Long detalleId = solJson.get("detalles").get(0).get("id").asLong();

        // 2. JEFE_COMPRAS autoriza
        mockMvc.perform(post("/api/traslados/" + trasladoId + "/autorizar")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("AUTORIZADO"));

        // 3. JEFE_SUCURSAL origen (Centro) despacha -> EN_TRANSITO
        mockMvc.perform(post("/api/traslados/" + trasladoId + "/despachar")
                        .header("Authorization", "Bearer " + jefeCentroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_TRANSITO"));

        // 4. JEFE_SUCURSAL destino (Laureles) confirma recepción de 14 unidades -> RECIBIDO
        mockMvc.perform(post("/api/traslados/" + trasladoId + "/recibir")
                        .header("Authorization", "Bearer " + jefeLaurelesToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "detalles": [{"detalleId": %d, "cantidadRecibida": 14.000}]
                                }
                                """.formatted(detalleId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andExpect(jsonPath("$.detalles[0].cantidadRecibida").value(14.0));

        // Verificar movimientos TRASLADO_SALIDA (Centro) y TRASLADO_ENTRADA (Laureles)
        mockMvc.perform(get("/api/inventario/movimientos")
                        .header("Authorization", "Bearer " + comprasToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoMovimiento", hasItem("TRASLADO_SALIDA")))
                .andExpect(jsonPath("$[*].tipoMovimiento", hasItem("TRASLADO_ENTRADA")));
    }
}
