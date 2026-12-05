package com.lacosecha.erp.dto.chatbot;

import java.math.BigDecimal;

public record ChatbotTopProductResponse(
        Long productoId,
        String producto,
        String categoria,
        BigDecimal cantidadVendida
) {
}
