package com.lacosecha.erp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lacosecha.erp.config.AppProperties;
import com.lacosecha.erp.dto.chatbot.ChatbotMessageRequest;
import com.lacosecha.erp.dto.chatbot.ChatbotMessageResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.security.ChatbotToolTokenService;
import com.lacosecha.erp.service.ChatbotService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChatbotServiceTest {

    private static final String SESSION_ID = "c478b03d-3b55-4533-8ef6-87347e5c4afb";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final AtomicReference<String> responseBody = new AtomicReference<>("{\"output\":\"Respuesta del agente\"}");
    private final AtomicReference<String> receivedPayload = new AtomicReference<>();

    private HttpServer server;
    private ChatbotService chatbotService;
    private ChatbotToolTokenService toolTokenService;
    private AppProperties properties;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/webhook", exchange -> {
            receivedPayload.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus.get(), body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();

        properties = new AppProperties();
        properties.getN8n().setWebhookUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/webhook");
        properties.getN8n().setToolSigningSecret("test-chatbot-tool-signing-secret-32-bytes");
        toolTokenService = new ChatbotToolTokenService(properties);
        chatbotService = new ChatbotService(properties, objectMapper, toolTokenService);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void enviaContextoAutenticadoYExtraeRespuestaDelWebhook() throws Exception {
        ChatbotMessageResponse response = chatbotService.enviarMensaje(
                userDetails(42L, RolUsuario.JEFE_SUCURSAL, 3L),
                new ChatbotMessageRequest("  ¿Qué productos están agotados?  ", SESSION_ID));

        JsonNode payload = objectMapper.readTree(receivedPayload.get());
        assertEquals("Respuesta del agente", response.respuesta());
        assertEquals("¿Qué productos están agotados?", payload.get("message").asText());
        assertEquals("42:" + SESSION_ID, payload.get("sessionId").asText());
        assertEquals(42L, payload.get("userId").asLong());
        assertEquals("JEFE_SUCURSAL", payload.get("role").asText());
        assertEquals(3L, payload.get("sucursalId").asLong());
        var toolContext = toolTokenService.validarBearer("Bearer " + payload.get("toolToken").asText());
        assertEquals(42L, toolContext.userId());
        assertEquals(RolUsuario.JEFE_SUCURSAL, toolContext.role());
        assertEquals(3L, toolContext.branchId());
    }

    @Test
    void rechazaRespuestaDelWebhookConFormatoDesconocido() {
        responseBody.set("{\"unexpected\":\"sin respuesta\"}");

        BusinessException exception = assertThrows(BusinessException.class, () ->
                chatbotService.enviarMensaje(
                        userDetails(1L, RolUsuario.GERENCIA, null),
                        new ChatbotMessageRequest("Consulta", SESSION_ID)));

        assertEquals(502, exception.getStatus().value());
    }

    @Test
    void informaFallaDelWebhookSinExponerSuRespuesta() {
        responseStatus.set(500);
        responseBody.set("error interno");

        BusinessException exception = assertThrows(BusinessException.class, () ->
                chatbotService.enviarMensaje(
                        userDetails(1L, RolUsuario.GERENCIA, null),
                        new ChatbotMessageRequest("Consulta", SESSION_ID)));

        assertEquals(502, exception.getStatus().value());
        assertEquals("El servicio de chat no está disponible temporalmente", exception.getMessage());
    }

    @Test
    void informaCuandoElWebhookNoEstaConfigurado() {
        AppProperties properties = new AppProperties();
        properties.getN8n().setToolSigningSecret("test-chatbot-tool-signing-secret-32-bytes");
        ChatbotService serviceWithoutWebhook = new ChatbotService(
                properties, objectMapper, new ChatbotToolTokenService(properties));

        BusinessException exception = assertThrows(BusinessException.class, () ->
                serviceWithoutWebhook.enviarMensaje(
                        userDetails(1L, RolUsuario.GERENCIA, null),
                        new ChatbotMessageRequest("Consulta", SESSION_ID)));

        assertEquals(503, exception.getStatus().value());
    }

    private CustomUserDetails userDetails(Long id, RolUsuario role, Long branchId) {
        Usuario user = new Usuario();
        user.setId(id);
        user.setNombre("Usuario de prueba");
        user.setNombreUsuario("usuario_prueba");
        user.setRol(role);
        if (branchId != null) {
            com.lacosecha.erp.model.entity.Sucursal branch = new com.lacosecha.erp.model.entity.Sucursal();
            branch.setId(branchId);
            user.setSucursal(branch);
        }
        return new CustomUserDetails(user);
    }
}
