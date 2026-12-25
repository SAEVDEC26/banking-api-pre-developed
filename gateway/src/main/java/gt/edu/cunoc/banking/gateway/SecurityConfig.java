package gt.edu.cunoc.banking.gateway;

import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

// Autenticación en la entrada: sin un token válido, la petición no llega a ningún servicio.
// Qué puede hacer cada rol y de quién es cada cuenta lo decide el servicio dueño del dato, que también valida
// el token: el Gateway no es la única defensa.
@Configuration
class SecurityConfig {

    @Bean
    SecurityFilterChain gatewaySecurity(HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/status").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll())   // sin ruta configurada: 404
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> { })
                .authenticationEntryPoint((request, response, failure) ->
                    errors.resolveException(request, response, null, failure)))
            .build();
    }

    // Comprueba firma, expiración y emisor.
    @Bean
    JwtDecoder jwtDecoder(@Value("${banking.security.jwt.secret}") String secret,
            @Value("${banking.security.jwt.issuer}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
            .withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }
}
