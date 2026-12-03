package com.lacosecha.erp.dto;

public record LoginResponse(
        String token,
        UsuarioResponse usuario
) {
}
