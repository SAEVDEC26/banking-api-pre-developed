package gt.edu.cunoc.banking.shared.security;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

// Lo común a todos los servicios para comprobar un token: firma, expiración, emisor y roles.
@Configuration
@EnableConfigurationProperties(JwtSettings.class)
public class TokenSupport {

    @Bean
    JwtDecoder jwtDecoder(JwtSettings settings) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey(settings.secret(), "JWT_SECRET"))
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(settings.issuer()));
        return decoder;
    }

    // Claim "roles": ["TELLER"] → autoridad ROLE_TELLER, la que comprueba hasRole("TELLER").
    public static JwtAuthenticationConverter rolesFromToken() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    public static boolean isTeller(Authentication caller) {
        return hasRole(caller, "ROLE_TELLER");
    }

    // Un CUSTOMER solo ve sus datos: su cliente viene en el claim customer_id del token.
    public static boolean ownsCustomer(Authentication caller, String customerId) {
        return caller instanceof JwtAuthenticationToken token && hasRole(caller, "ROLE_CUSTOMER")
            && token.getToken().getClaim("customer_id") instanceof Number own
            && String.valueOf(own.longValue()).equals(customerId);
    }

    private static boolean hasRole(Authentication caller, String role) {
        return caller != null && AuthorityUtils.authorityListToSet(caller.getAuthorities()).contains(role);
    }

    // HS256 exige una clave de al menos 256 bits (32 bytes).
    static SecretKey secretKey(String secret, String name) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException(name + " debe tener al menos 32 bytes");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
