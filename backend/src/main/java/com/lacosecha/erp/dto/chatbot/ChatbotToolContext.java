package com.lacosecha.erp.dto.chatbot;

import com.lacosecha.erp.model.enums.RolUsuario;

public record ChatbotToolContext(Long userId, RolUsuario role, Long branchId) {
}
