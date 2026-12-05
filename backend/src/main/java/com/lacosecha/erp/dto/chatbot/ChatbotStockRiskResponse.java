package com.lacosecha.erp.dto.chatbot;

import java.math.BigDecimal;

public record ChatbotStockRiskResponse(
        Long sucursalId,
        String sucursal,
        Long productoId,
        String producto,
        String categoria,
        BigDecimal stockActual,
        BigDecimal stockMinimo,
        BigDecimal faltante
) {
}
