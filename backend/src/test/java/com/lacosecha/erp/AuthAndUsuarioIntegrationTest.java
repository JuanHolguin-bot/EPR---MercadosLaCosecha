package com.lacosecha.erp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthAndUsuarioIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = """
                {"nombreUsuario":"%s","password":"%s"}
                """.formatted(username, password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void loginFailsWithInvalidPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"admin","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rbacRulesForGerenciaJefeSucursalAndCajero() throws Exception {
        String adminToken = loginAndGetToken("admin", "admin123");

        // GERENCIA crea JEFE_SUCURSAL en Sucursal 1 (Centro)
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Jefe Centro",
                                  "nombreUsuario": "jefe_centro",
                                  "password": "password123",
                                  "rol": "JEFE_SUCURSAL",
                                  "sucursalId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("JEFE_SUCURSAL"))
                .andExpect(jsonPath("$.sucursalId").value(1));

        // GERENCIA crea CAJERO en Sucursal 2 (Laureles)
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Cajero Laureles",
                                  "nombreUsuario": "cajero_laureles",
                                  "password": "password123",
                                  "rol": "CAJERO",
                                  "sucursalId": 2
                                }
                                """))
                .andExpect(status().isCreated());

        // Login como JEFE_SUCURSAL de Centro
        String jefeToken = loginAndGetToken("jefe_centro", "password123");

        // Puede crear CAJERO en Centro (sucursalId = 1)
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + jefeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Cajero Centro",
                                  "nombreUsuario": "cajero_centro",
                                  "password": "password123",
                                  "rol": "CAJERO",
                                  "sucursalId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sucursalId").value(1));

        // Al listar, solo ve cajeros de Centro (no ve admin ni cajero_laureles)
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + jefeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombreUsuario", hasItem("cajero_centro")))
                .andExpect(jsonPath("$[*].nombreUsuario", not(hasItem("cajero_laureles"))))
                .andExpect(jsonPath("$[*].nombreUsuario", not(hasItem("admin"))));

        // No puede crear CAJERO en otra sucursal (sucursalId = 2)
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + jefeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Intruso",
                                  "nombreUsuario": "intruso1",
                                  "password": "password123",
                                  "rol": "CAJERO",
                                  "sucursalId": 2
                                }
                                """))
                .andExpect(status().isForbidden());

        // No puede crear otro JEFE_SUCURSAL
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + jefeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Otro Jefe",
                                  "nombreUsuario": "intruso2",
                                  "password": "password123",
                                  "rol": "JEFE_SUCURSAL",
                                  "sucursalId": 1
                                }
                                """))
                .andExpect(status().isForbidden());

        // CAJERO no puede acceder a /api/usuarios
        String cajeroToken = loginAndGetToken("cajero_centro", "password123");
        mockMvc.perform(get("/api/usuarios")
                        .header("Authorization", "Bearer " + cajeroToken))
                .andExpect(status().isForbidden());
    }
}
