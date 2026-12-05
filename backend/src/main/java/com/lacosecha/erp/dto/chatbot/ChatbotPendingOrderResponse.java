package com.lacosecha.erp.dto.chatbot;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ChatbotPendingOrderResponse(
        String codigoOrden,
        String proveedor,
        String sucursal,
        String estado,
        LocalDateTime fechaEmision,
        LocalDate fechaEntregaEstimada
) {
}
