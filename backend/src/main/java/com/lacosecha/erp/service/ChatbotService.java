package com.lacosecha.erp.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lacosecha.erp.config.AppProperties;
import com.lacosecha.erp.dto.chatbot.ChatbotMessageRequest;
import com.lacosecha.erp.dto.chatbot.ChatbotMessageResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.security.ChatbotToolTokenService;
import com.lacosecha.erp.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class ChatbotService {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(60);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final ChatbotToolTokenService toolTokenService;

    public ChatbotService(AppProperties appProperties,
                          ObjectMapper objectMapper,
                          ChatbotToolTokenService toolTokenService) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.toolTokenService = toolTokenService;
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public ChatbotMessageResponse enviarMensaje(CustomUserDetails usuario, ChatbotMessageRequest request) {
        URI webhookUri = obtenerWebhookUri();
        Map<String, Object> payload = crearPayload(usuario, request);

        try {
            ResponseEntity<String> response = restClient.post()
                    .uri(webhookUri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toEntity(String.class);
            return new ChatbotMessageResponse(extraerRespuesta(response));
        } catch (RestClientException ex) {
            throw new BusinessException(
                    "El servicio de chat no está disponible temporalmente",
                    HttpStatus.BAD_GATEWAY);
        }
    }

    private URI obtenerWebhookUri() {
        String webhookUrl = appProperties.getN8n().getWebhookUrl();
        if (webhookUrl == null || webhookUrl.isBlank()) {
            throw new BusinessException("El servicio de chat no está configurado", HttpStatus.SERVICE_UNAVAILABLE);
        }

        try {
            URI uri = URI.create(webhookUrl);
            if (uri.getHost() == null || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))) {
                throw new IllegalArgumentException("Invalid webhook URI");
            }
            return uri;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("La configuración del servicio de chat no es válida",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private Map<String, Object> crearPayload(CustomUserDetails usuario, ChatbotMessageRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", request.message().trim());
        body.put("sessionId", usuario.getId() + ":" + request.sessionId());
        body.put("userId", usuario.getId());
        body.put("role", usuario.getRol().name());
        body.put("sucursalId", usuario.getSucursalId());
        body.put("toolToken", toolTokenService.emitir(usuario));
        body.put("backendBaseUrl", appProperties.getN8n().getPublicBaseUrl());
        return body;
    }

    private String extraerRespuesta(ResponseEntity<String> response) {
        String body = response.getBody();
        if (body == null || body.isBlank()) {
            throw respuestaInvalida();
        }

        try {
            JsonNode root = objectMapper.readTree(body);
            Optional<String> answer = extraerTexto(root);
            return answer.filter(text -> !text.isBlank())
                    .orElseThrow(this::respuestaInvalida);
        } catch (JsonProcessingException ex) {
            throw respuestaInvalida();
        }
    }

    private Optional<String> extraerTexto(JsonNode root) {
        if (root == null) {
            return Optional.empty();
        }
        if (root.isTextual()) {
            return Optional.of(root.asText());
        }
        if (!root.isObject()) {
            return Optional.empty();
        }

        for (String field : new String[]{"output", "response", "message"}) {
            JsonNode value = root.get(field);
            if (value != null && value.isTextual()) {
                return Optional.of(value.asText());
            }
        }
        return Optional.empty();
    }

    private BusinessException respuestaInvalida() {
        return new BusinessException(
                "El servicio de chat devolvió una respuesta inválida",
                HttpStatus.BAD_GATEWAY);
    }
}
