package gt.edu.cunoc.banking.shared.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

// Servidor de recursos sin estado: cada petición trae su JWT y la API lo valida sola
// (firma, expiración y emisor), sin consultar a nadie. Lo no listado requiere token.
@Configuration
@EnableConfigurationProperties(JwtSettings.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, ResourceOwnership owner,
                                    ProblemDetailsSecurityHandler problems) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)            // sin cookies de sesión: no aplica CSRF
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/status", "/v3/api-docs/**", "/swagger-ui.html",
                    "/swagger-ui/**").permitAll()
                // La infraestructura (Docker, un balanceador) consulta la salud sin token; no muestra detalles.
                .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers("/actuator/**").hasRole("TELLER")
                // TELLER, o el CUSTOMER dueño del cliente {id}
                .requestMatchers(HttpMethod.GET, "/api/v1/customers/{id}", "/api/v1/customers/{id}/accounts",
                    "/api/v1/customers/{id}/profile-with-accounts", "/api/v1/customers/{id}/photo")
                .access((authentication, context) -> new AuthorizationDecision(
                    owner.isTeller(authentication.get())
                        || owner.ownsCustomer(authentication.get(), context.getVariables().get("id"))))
                // TELLER, o el CUSTOMER dueño de la cuenta {id}
                .requestMatchers(HttpMethod.GET, "/api/v1/accounts/{id}/statement")
                .access((authentication, context) -> new AuthorizationDecision(
                    owner.isTeller(authentication.get())
                        || owner.ownsAccount(authentication.get(), context.getVariables().get("id"))))
                // El dueño de la cuenta de origen se comprueba en TransferEndpoint (viene en el cuerpo).
                .requestMatchers(HttpMethod.POST, "/api/v1/transfers").hasRole("CUSTOMER")
                .requestMatchers("/api/v1/customers", "/api/v1/customers/**", "/api/v1/accounts",
                    "/api/v1/accounts/**", "/api/v1/reports/**", "/api/v1/audit-events",
                    "/api/v1/notifications").hasRole("TELLER")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesFromToken()))
                .authenticationEntryPoint(problems)
                .accessDeniedHandler(problems))
            .build();
    }

    // Claim "roles": ["TELLER"] → autoridad ROLE_TELLER, la que comprueba hasRole("TELLER").
    private static JwtAuthenticationConverter rolesFromToken() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    JwtDecoder jwtDecoder(JwtSettings settings) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey(settings))
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(settings.issuer()));
        return decoder;
    }

    @Bean
    JwtEncoder jwtEncoder(JwtSettings settings) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey(settings)));
    }

    // HS256 exige una clave de al menos 256 bits (32 bytes).
    private static SecretKey secretKey(JwtSettings settings) {
        byte[] bytes = settings.secret() == null ? new byte[0] : settings.secret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
