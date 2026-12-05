package com.lacosecha.erp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lacosecha.erp.dto.chatbot.ChatbotMessageRequest;
import com.lacosecha.erp.dto.chatbot.ChatbotMessageResponse;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.security.ChatbotToolTokenService;
import com.lacosecha.erp.repository.UsuarioRepository;
import com.lacosecha.erp.service.ChatbotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChatbotIntegrationTest {

    private static final String SESSION_ID = "c478b03d-3b55-4533-8ef6-87347e5c4afb";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ChatbotToolTokenService chatbotToolTokenService;

    @MockitoBean
    private ChatbotService chatbotService;

    private final Map<RolUsuario, String> tokensByRole = new LinkedHashMap<>();

    @BeforeEach
    void createUsersAndTokens() throws Exception {
        String adminToken = login("admin", "admin123");
        for (RolUsuario role : RolUsuario.values()) {
            String username = "chat_" + role.name().toLowerCase();
            createUser(adminToken, username, role);
            tokensByRole.put(role, login(username, "password123"));
        }
    }

    @Test
    void permiteChatSoloALosRolesAutorizados() throws Exception {
        when(chatbotService.enviarMensaje(any(CustomUserDetails.class), any(ChatbotMessageRequest.class)))
                .thenReturn(new ChatbotMessageResponse("Respuesta de prueba"));

        for (RolUsuario role : new RolUsuario[]{
                RolUsuario.JEFE_SUCURSAL, RolUsuario.JEFE_COMPRAS, RolUsuario.GERENCIA}) {
            mockMvc.perform(post("/api/chatbot/mensajes")
                            .header("Authorization", "Bearer " + tokensByRole.get(role))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"message":"Consulta válida","sessionId":"%s"}
                                    """.formatted(SESSION_ID)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.respuesta").value("Respuesta de prueba"));
        }

        verify(chatbotService, times(3))
                .enviarMensaje(any(CustomUserDetails.class), any(ChatbotMessageRequest.class));
    }

    @Test
    void rechazaCajeroYUsuariosNoAutenticados() throws Exception {
        mockMvc.perform(post("/api/chatbot/mensajes")
                        .header("Authorization", "Bearer " + tokensByRole.get(RolUsuario.CAJERO))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/chatbot/mensajes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(chatbotService);
    }

    @Test
    void validaMensajeYSesionAntesDeInvocarElWebhook() throws Exception {
        mockMvc.perform(post("/api/chatbot/mensajes")
                        .header("Authorization", "Bearer " + tokensByRole.get(RolUsuario.GERENCIA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":" ","sessionId":"no-es-uuid"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatbotService);
    }

    @Test
    void lasHerramientasDeConsultaUsanTokenFirmadoYRestringenLaSucursal() throws Exception {
        var branchManager = usuarioRepository.findByNombreUsuario("chat_jefe_sucursal").orElseThrow();
        String toolToken = chatbotToolTokenService.emitir(new CustomUserDetails(branchManager));

        mockMvc.perform(get("/api/chatbot/tools/ventas-por-sucursal")
                        .header("Authorization", "Bearer " + toolToken)
                        .param("desde", "2026-01-01")
                        .param("hasta", "2026-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sucursalId").value(1));

        mockMvc.perform(get("/api/chatbot/tools/riesgo-stock")
                        .header("Authorization", "Bearer " + toolToken)
                        .param("sucursalId", "2"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/chatbot/tools/ventas-por-sucursal")
                        .header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombreUsuario":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private void createUser(String adminToken, String username, RolUsuario role) throws Exception {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("nombre", "Usuario " + role.name());
        request.put("nombreUsuario", username);
        request.put("password", "password123");
        request.put("rol", role.name());
        request.put("sucursalId", role == RolUsuario.JEFE_SUCURSAL || role == RolUsuario.CAJERO ? 1 : null);

        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private String validRequest() {
        return """
                {"message":"Consulta válida","sessionId":"%s"}
                """.formatted(SESSION_ID);
    }
}
