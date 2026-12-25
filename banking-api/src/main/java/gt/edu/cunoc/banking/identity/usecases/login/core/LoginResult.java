package gt.edu.cunoc.banking.identity.usecases.login.core;

import java.time.Instant;

public record LoginResult(String accessToken, Instant expiresAt) {
}
