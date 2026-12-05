package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.chatbot.ChatbotMessageRequest;
import com.lacosecha.erp.dto.chatbot.ChatbotMessageResponse;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.ChatbotService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chatbot")
public class ChatbotController {

    private final ChatbotService chatbotService;

    public ChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    @PostMapping("/mensajes")
    @PreAuthorize("hasAnyRole('JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA')")
    public ChatbotMessageResponse enviarMensaje(
            @AuthenticationPrincipal CustomUserDetails usuario,
            @Valid @RequestBody ChatbotMessageRequest request) {
        return chatbotService.enviarMensaje(usuario, request);
    }
}
