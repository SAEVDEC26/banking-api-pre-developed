package gt.edu.cunoc.banking.gateway;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

// Firma tokens reales con una clave solo para pruebas.
final class TestJwt {

    static final String SECRET = "clave-de-pruebas-del-gateway-de-32-bytes-o-mas";

    private TestJwt() { }

    static String bearer(String issuer, long secondsToExpire) {
        Instant expiresAt = Instant.now().plusSeconds(secondsToExpire);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject("cajero.prueba")
            .issuedAt(expiresAt.minusSeconds(3600)).expiresAt(expiresAt).build();
        return "Bearer " + new NimbusJwtEncoder(new ImmutableSecret<>(SECRET.getBytes(StandardCharsets.UTF_8)))
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
