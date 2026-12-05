package com.lacosecha.erp.dto.chatbot;

import java.math.BigDecimal;

public record ChatbotSalesByBranchResponse(
        Long sucursalId,
        String sucursal,
        BigDecimal ventasBaseSinIva,
        long facturas
) {
}
