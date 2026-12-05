package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.chatbot.ChatbotPendingOrderResponse;
import com.lacosecha.erp.dto.chatbot.ChatbotSalesByBranchResponse;
import com.lacosecha.erp.dto.chatbot.ChatbotStockRiskResponse;
import com.lacosecha.erp.dto.chatbot.ChatbotTopProductResponse;
import com.lacosecha.erp.service.ChatbotToolService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/chatbot/tools")
public class ChatbotToolsController {

    private final ChatbotToolService chatbotToolService;

    public ChatbotToolsController(ChatbotToolService chatbotToolService) {
        this.chatbotToolService = chatbotToolService;
    }

    @GetMapping("/productos-mas-vendidos")
    public List<ChatbotTopProductResponse> productosMasVendidos(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long sucursalId,
            @RequestParam(required = false) Integer limite) {
        return chatbotToolService.productosMasVendidos(authorization, desde, hasta, sucursalId, limite);
    }

    @GetMapping("/riesgo-stock")
    public List<ChatbotStockRiskResponse> productosEnRiesgo(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestParam(required = false) Long sucursalId) {
        return chatbotToolService.productosEnRiesgo(authorization, sucursalId);
    }

    @GetMapping("/ventas-por-sucursal")
    public List<ChatbotSalesByBranchResponse> ventasPorSucursal(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return chatbotToolService.ventasPorSucursal(authorization, desde, hasta);
    }

    @GetMapping("/ordenes-pendientes")
    public List<ChatbotPendingOrderResponse> ordenesPendientes(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestParam(required = false) Long sucursalId) {
        return chatbotToolService.ordenesPendientes(authorization, sucursalId);
    }
}
