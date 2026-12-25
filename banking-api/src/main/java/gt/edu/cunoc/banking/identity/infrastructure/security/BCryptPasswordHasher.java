package gt.edu.cunoc.banking.identity.infrastructure.security;

import gt.edu.cunoc.banking.identity.core.port.out.IPasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

// BCrypt: hash adaptativo con sal; comparar es lento a propósito.
@Component
class BCryptPasswordHasher implements IPasswordHasher {

    // Hash ficticio (de un valor aleatorio que nadie conoce) para comparar cuando el usuario no existe.
    private static final String UNKNOWN_USER_HASH = "$2a$10$YICK6NJnpNAAyXJv298Y1e5rTzRYck0XqHOly6U2LSGCp6BSi0cSm";

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        if (passwordHash == null) {
            encoder.matches(rawPassword, UNKNOWN_USER_HASH);   // mismo costo que un usuario real
            return false;
        }
        return encoder.matches(rawPassword, passwordHash);
    }

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }
}
