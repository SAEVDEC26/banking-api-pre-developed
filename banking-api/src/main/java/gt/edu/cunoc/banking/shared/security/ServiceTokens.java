package gt.edu.cunoc.banking.shared.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

// Credencial de este servicio ante otro. Dura un minuto y sirve para un solo destino (aud): si se filtra, sirve
// poco. No se reenvía el token del usuario: la llamada la hace el servicio, no la persona.
@Component
@EnableConfigurationProperties(ServiceTokenSettings.class)
public class ServiceTokens {

    private static final Duration TTL = Duration.ofMinutes(1);

    private final JwtEncoder encoder;
    private final String self;

    ServiceTokens(ServiceTokenSettings settings, @Value("${spring.application.name}") String self) {
        byte[] secret = settings.secret() == null ? new byte[0] : settings.secret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32) {
            throw new IllegalStateException("SERVICE_JWT_SECRET debe tener al menos 32 bytes");
        }
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secret));
        this.self = self;
    }

    public String issueFor(String targetService) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(ServiceTokenSettings.ISSUER).subject(self).audience(List.of(targetService))
            .issuedAt(now).expiresAt(now.plus(TTL))
            .claim("roles", List.of("SERVICE"))
            .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
    }
}
