package com.lacosecha.erp.security;

import com.lacosecha.erp.config.AppProperties;
import com.lacosecha.erp.model.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private final AppProperties appProperties;

    public JwtService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public String generateToken(Usuario usuario) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + appProperties.getSecurity().getJwtExpirationMs());

        return Jwts.builder()
                .subject(usuario.getNombreUsuario())
                .claim("user_id", usuario.getId())
                .claim("rol", usuario.getRol().name())
                .claim("sucursal_id", usuario.getSucursal() != null ? usuario.getSucursal().getId() : null)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Extrae el nombre_usuario desde un JWT local o emitido por Supabase Auth.
     */
    public String extractNombreUsuario(String token) {
        Claims claims = parseClaims(token);

        Object userMetadataObj = claims.get("user_metadata");
        if (userMetadataObj instanceof Map<?, ?> metadata) {
            Object metaUsername = metadata.get("nombre_usuario");
            if (metaUsername instanceof String s && !s.isBlank()) {
                return s;
            }
        }

        String email = claims.get("email", String.class);
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@'));
        }

        return claims.getSubject();
    }

    public boolean isTokenValid(String token) {
        try {
            Claims claims = parseClaims(token);
            return claims.getExpiration() == null || claims.getExpiration().after(new Date());
        } catch (Exception ex) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = appProperties.getSupabase().getJwtSecret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
