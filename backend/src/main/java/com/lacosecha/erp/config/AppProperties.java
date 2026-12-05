package com.lacosecha.erp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Supabase supabase = new Supabase();
    private Security security = new Security();
    private Ventas ventas = new Ventas();
    private N8n n8n = new N8n();

    public Supabase getSupabase() {
        return supabase;
    }

    public void setSupabase(Supabase supabase) {
        this.supabase = supabase;
    }

    public Security getSecurity() {
        return security;
    }

    public void setSecurity(Security security) {
        this.security = security;
    }

    public Ventas getVentas() {
        return ventas;
    }

    public void setVentas(Ventas ventas) {
        this.ventas = ventas;
    }

    public N8n getN8n() {
        return n8n;
    }

    public void setN8n(N8n n8n) {
        this.n8n = n8n;
    }

    public static class Supabase {
        private String url = "";
        private String anonKey = "";
        private String serviceRoleKey = "";
        private String jwtSecret = "";
        private String emailDomain = "lacosecha.local";

        public boolean isAuthEnabled() {
            return url != null && !url.isBlank() && anonKey != null && !anonKey.isBlank();
        }

        public boolean isAdminEnabled() {
            return url != null && !url.isBlank() && serviceRoleKey != null && !serviceRoleKey.isBlank();
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getAnonKey() {
            return anonKey;
        }

        public void setAnonKey(String anonKey) {
            this.anonKey = anonKey;
        }

        public String getServiceRoleKey() {
            return serviceRoleKey;
        }

        public void setServiceRoleKey(String serviceRoleKey) {
            this.serviceRoleKey = serviceRoleKey;
        }

        public String getJwtSecret() {
            return jwtSecret;
        }

        public void setJwtSecret(String jwtSecret) {
            this.jwtSecret = jwtSecret;
        }

        public String getEmailDomain() {
            return emailDomain;
        }

        public void setEmailDomain(String emailDomain) {
            this.emailDomain = emailDomain;
        }
    }

    public static class Security {
        private long jwtExpirationMs = 28800000L;
        private String corsAllowedOrigins = "http://localhost:5173";

        public long getJwtExpirationMs() {
            return jwtExpirationMs;
        }

        public void setJwtExpirationMs(long jwtExpirationMs) {
            this.jwtExpirationMs = jwtExpirationMs;
        }

        public String getCorsAllowedOrigins() {
            return corsAllowedOrigins;
        }

        public void setCorsAllowedOrigins(String corsAllowedOrigins) {
            this.corsAllowedOrigins = corsAllowedOrigins;
        }
    }

    public static class Ventas {
        /** Porcentaje de IVA aplicado a las ventas. Los precios de venta ya lo incluyen. */
        private BigDecimal ivaPorcentaje = new BigDecimal("19.00");

        public BigDecimal getIvaPorcentaje() {
            return ivaPorcentaje;
        }

        public void setIvaPorcentaje(BigDecimal ivaPorcentaje) {
            this.ivaPorcentaje = ivaPorcentaje;
        }
    }

    public static class N8n {
        private String webhookUrl = "";
        private String publicBaseUrl = "";
        private String toolSigningSecret = "";

        public String getWebhookUrl() {
            return webhookUrl;
        }

        public void setWebhookUrl(String webhookUrl) {
            this.webhookUrl = webhookUrl;
        }

        public String getPublicBaseUrl() {
            return publicBaseUrl;
        }

        public void setPublicBaseUrl(String publicBaseUrl) {
            this.publicBaseUrl = publicBaseUrl;
        }

        public String getToolSigningSecret() {
            return toolSigningSecret;
        }

        public void setToolSigningSecret(String toolSigningSecret) {
            this.toolSigningSecret = toolSigningSecret;
        }
    }
}
