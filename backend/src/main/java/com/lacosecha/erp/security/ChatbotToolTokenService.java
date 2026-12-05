package com.lacosecha.erp.security;

import com.lacosecha.erp.config.AppProperties;
import com.lacosecha.erp.dto.chatbot.ChatbotToolContext;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.model.enums.RolUsuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

@Service
public class ChatbotToolTokenService {

    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(5);
    private static final String TOOL_SCOPE = "chatbot:read";

    private final AppProperties appProperties;

    public ChatbotToolTokenService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public String emitir(CustomUserDetails usuario) {
        if (!rolPermitido(usuario.getRol())) {
            throw new BusinessException("No tienes permisos para usar las consultas del chatbot",
                    HttpStatus.FORBIDDEN);
        }

        Date now = new Date();
        var builder = Jwts.builder()
                .subject(String.valueOf(usuario.getId()))
                .claim("role", usuario.getRol().name())
                .claim("scope", TOOL_SCOPE)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + TOKEN_LIFETIME.toMillis()));
        if (usuario.getSucursalId() != null) {
            builder.claim("branch_id", usuario.getSucursalId());
        }
        return builder.signWith(signingKey()).compact();
    }

    public ChatbotToolContext validarBearer(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw noAutorizado();
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey())
                    .build()
                    .parseSignedClaims(authorization.substring(7))
                    .getPayload();

            if (!TOOL_SCOPE.equals(claims.get("scope", String.class))) {
                throw noAutorizado();
            }

            Long userId = Long.valueOf(claims.getSubject());
            RolUsuario role = RolUsuario.valueOf(claims.get("role", String.class));
            Number branchClaim = claims.get("branch_id", Number.class);
            Long branchId = branchClaim == null ? null : branchClaim.longValue();
            if (!rolPermitido(role)) {
                throw noAutorizado();
            }
            return new ChatbotToolContext(userId, role, branchId);
        } catch (JwtException | IllegalArgumentException ex) {
            throw noAutorizado();
        }
    }

    private SecretKey signingKey() {
        String secret = appProperties.getN8n().getToolSigningSecret();
        byte[] keyBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new BusinessException(
                    "La autenticación de herramientas del chatbot no está configurada",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private boolean rolPermitido(RolUsuario role) {
        return role == RolUsuario.JEFE_SUCURSAL
                || role == RolUsuario.JEFE_COMPRAS
                || role == RolUsuario.GERENCIA;
    }

    private BusinessException noAutorizado() {
        return new BusinessException("Token de herramienta inválido o expirado", HttpStatus.UNAUTHORIZED);
    }
}
