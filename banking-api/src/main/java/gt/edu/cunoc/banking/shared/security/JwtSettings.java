package gt.edu.cunoc.banking.shared.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

// banking.security.jwt.*: la clave llega de JWT_SECRET (variable de entorno o .env), nunca de Git.
@ConfigurationProperties("banking.security.jwt")
public record JwtSettings(String secret, String issuer, Duration ttl) {
}
