package gt.edu.cunoc.banking.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

// banking.security.service-token.*: clave compartida entre servicios (SERVICE_JWT_SECRET), distinta de la que
// firma los tokens de usuario.
@ConfigurationProperties("banking.security.service-token")
public record ServiceTokenSettings(String secret) {

    static final String ISSUER = "banking-internal";
}
