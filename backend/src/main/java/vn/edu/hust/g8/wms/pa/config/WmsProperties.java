package vn.edu.hust.g8.wms.pa.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "wms")
public class WmsProperties {

    private final Jwt jwt = new Jwt();
    private final Mail mail = new Mail();
    private final Cors cors = new Cors();

    public Jwt getJwt() {
        return jwt;
    }

    public Mail getMail() {
        return mail;
    }

    public Cors getCors() {
        return cors;
    }

    public static class Jwt {
        private String secret = "G8InternalWmsSuperSecretJwtKeyForHs256Signing2026HustIt3120!";
        private long expirationMs = 86400000L;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getExpirationMs() {
            return expirationMs;
        }

        public void setExpirationMs(long expirationMs) {
            this.expirationMs = expirationMs;
        }
    }

    public static class Mail {
        private boolean enabled = false;
        private String from = "wms-noreply@organization.vn";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }
    }

    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of(
                "http://localhost:8080",
                "http://localhost:3000",
                "http://127.0.0.1:8080"
        ));

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }
}
