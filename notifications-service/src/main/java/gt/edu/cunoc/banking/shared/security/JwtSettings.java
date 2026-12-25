package gt.edu.cunoc.banking.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Este servicio no emite tokens de usuario: solo comprueba los que firma banking-api con JWT_SECRET.
@ConfigurationProperties("banking.security.jwt")
public record JwtSettings(String secret, String issuer) {
}
