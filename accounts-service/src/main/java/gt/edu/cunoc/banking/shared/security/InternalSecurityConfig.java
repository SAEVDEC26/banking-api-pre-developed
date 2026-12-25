package gt.edu.cunoc.banking.shared.security;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

// Cadena aparte para /internal/**, las rutas que usan otros servicios. Solo acepta tokens de servicio: el de un
// usuario, aunque sea cajero, tiene otra firma y se rechaza. Y al revés, un token de servicio no abre /api/**.
@Configuration
@EnableConfigurationProperties(ServiceTokenSettings.class)
class InternalSecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain internalSecurity(HttpSecurity http, ServiceTokenSettings settings,
            @Value("${spring.application.name}") String self, ProblemDetailsSecurityHandler problems) throws Exception {
        return http
            .securityMatcher("/internal/**")
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("SERVICE"))
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.decoder(serviceTokenDecoder(settings, self))
                    .jwtAuthenticationConverter(TokenSupport.rolesFromToken()))
                .authenticationEntryPoint(problems)
                .accessDeniedHandler(problems))
            .build();
    }

    // Además de firma, expiración y emisor, comprueba el destinatario (aud): un token emitido para otro
    // servicio no sirve aquí.
    private static JwtDecoder serviceTokenDecoder(ServiceTokenSettings settings, String self) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
            .withSecretKey(TokenSupport.secretKey(settings.secret(), "SERVICE_JWT_SECRET"))
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefaultWithIssuer(ServiceTokenSettings.ISSUER),
            new JwtClaimValidator<List<String>>("aud", audience -> audience != null && audience.contains(self))));
        return decoder;
    }
}
