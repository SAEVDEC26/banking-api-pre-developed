package gt.edu.cunoc.banking.identity.infrastructure.security;

import gt.edu.cunoc.banking.identity.core.port.out.ITokenIssuer;
import gt.edu.cunoc.banking.identity.core.port.out.IssuedToken;
import gt.edu.cunoc.banking.identity.domain.AppUser;
import gt.edu.cunoc.banking.shared.security.JwtSettings;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

// Emite un JWT firmado con HMAC (HS256). Quien valide el token necesita la misma clave, no esta clase.
@Component
class JwtTokenIssuer implements ITokenIssuer {

    private final JwtEncoder encoder;
    private final JwtSettings settings;

    JwtTokenIssuer(JwtEncoder encoder, JwtSettings settings) {
        this.encoder = encoder;
        this.settings = settings;
    }

    @Override
    public IssuedToken issue(AppUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(settings.ttl());
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
            .issuer(settings.issuer())
            .subject(user.username())
            .issuedAt(now)
            .expiresAt(expiresAt)
            .claim("roles", List.of(user.role().name()));
        if (user.customerId() != null) {
            claims.claim("customer_id", user.customerId());
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }
}
