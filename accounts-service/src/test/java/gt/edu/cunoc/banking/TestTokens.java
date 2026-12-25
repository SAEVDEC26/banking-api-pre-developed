package gt.edu.cunoc.banking;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

// Tokens simulados (spring-security-test): la petición llega autenticada sin firmar un JWT real.
public final class TestTokens {

    private TestTokens() { }

    public static RequestPostProcessor teller() {
        return jwt().jwt(token -> token.subject("cajero.prueba"))
            .authorities(new SimpleGrantedAuthority("ROLE_TELLER"));
    }

    public static RequestPostProcessor customer(long customerId) {
        return jwt().jwt(token -> token.subject("cliente.prueba").claim("customer_id", customerId))
            .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
    }
}
