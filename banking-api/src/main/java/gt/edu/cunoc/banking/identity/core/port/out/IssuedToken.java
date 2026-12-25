package gt.edu.cunoc.banking.identity.core.port.out;

import java.time.Instant;

public record IssuedToken(String value, Instant expiresAt) {
}
