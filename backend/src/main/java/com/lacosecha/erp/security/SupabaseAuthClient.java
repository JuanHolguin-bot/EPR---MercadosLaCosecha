package com.lacosecha.erp.security;

import com.lacosecha.erp.config.AppProperties;
import com.lacosecha.erp.model.entity.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class SupabaseAuthClient {

    private static final Logger log = LoggerFactory.getLogger(SupabaseAuthClient.class);

    private final AppProperties appProperties;
    private final RestClient restClient;

    public SupabaseAuthClient(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.restClient = RestClient.create();
    }

    public Optional<String> signInWithPassword(String nombreUsuario, String password) {
        if (!appProperties.getSupabase().isAuthEnabled()) {
            return Optional.empty();
        }

        String url = appProperties.getSupabase().getUrl() + "/auth/v1/token?grant_type=password";
        String email = buildAuthEmail(nombreUsuario);

        Map<?, ?> response = restClient.post()
                .uri(url)
                .header("apikey", appProperties.getSupabase().getAnonKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email, "password", password))
                .retrieve()
                .body(Map.class);

        if (response != null && response.get("access_token") instanceof String token) {
            return Optional.of(token);
        }
        return Optional.empty();
    }

    public void syncCreateUser(Usuario usuario, String rawPassword) {
        if (!appProperties.getSupabase().isAdminEnabled()) {
            return;
        }

        String url = appProperties.getSupabase().getUrl() + "/auth/v1/admin/users";
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("nombre", usuario.getNombre());
        metadata.put("nombre_usuario", usuario.getNombreUsuario());
        metadata.put("rol", usuario.getRol().name());
        if (usuario.getSucursal() != null) {
            metadata.put("sucursal_id", usuario.getSucursal().getId());
        }

        Map<String, Object> body = Map.of(
                "email", buildAuthEmail(usuario.getNombreUsuario()),
                "password", rawPassword,
                "email_confirm", true,
                "user_metadata", metadata
        );

        try {
            restClient.post()
                    .uri(url)
                    .header("apikey", appProperties.getSupabase().getServiceRoleKey())
                    .header("Authorization", "Bearer " + appProperties.getSupabase().getServiceRoleKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("No se pudo sincronizar creación de usuario '{}' en Supabase Auth: {}", usuario.getNombreUsuario(), ex.getMessage());
        }
    }

    public String buildAuthEmail(String nombreUsuario) {
        return nombreUsuario.toLowerCase() + "@" + appProperties.getSupabase().getEmailDomain();
    }
}
