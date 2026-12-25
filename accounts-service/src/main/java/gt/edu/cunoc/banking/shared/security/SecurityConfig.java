package gt.edu.cunoc.banking.shared.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

// Reglas propias del servicio. Vuelve a comprobar el token aunque el Gateway ya lo hizo.
@Configuration
class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, ResourceOwnership owner,
                                    ProblemDetailsSecurityHandler problems) throws Exception {
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/v1/status", "/v3/api-docs/**", "/swagger-ui.html",
                    "/swagger-ui/**", "/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers("/actuator/**").hasRole("TELLER")
                // TELLER, o el CUSTOMER dueño del cliente {id}
                .requestMatchers(HttpMethod.GET, "/api/v1/customers/{id}/accounts")
                .access((authentication, context) -> new AuthorizationDecision(
                    owner.isTeller(authentication.get())
                        || owner.ownsCustomer(authentication.get(), context.getVariables().get("id"))))
                // TELLER, o el CUSTOMER dueño de la cuenta {id}
                .requestMatchers(HttpMethod.GET, "/api/v1/accounts/{id}/statement")
                .access((authentication, context) -> new AuthorizationDecision(
                    owner.isTeller(authentication.get())
                        || owner.ownsAccount(authentication.get(), context.getVariables().get("id"))))
                // El dueño de la cuenta de origen se comprueba en TransferEndpoint (viene en el cuerpo).
                .requestMatchers(HttpMethod.POST, "/api/v1/transfers", "/api/v1/interbank-transfers").hasRole("CUSTOMER")
                .requestMatchers("/api/v1/accounts", "/api/v1/accounts/**").hasRole("TELLER")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(TokenSupport.rolesFromToken()))
                .authenticationEntryPoint(problems)
                .accessDeniedHandler(problems))
            .build();
    }
}
