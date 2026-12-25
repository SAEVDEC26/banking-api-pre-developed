package gt.edu.cunoc.banking.notifications.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

// Cuántas veces se intenta un envío y cuánto se espera: la espera se duplica en cada fallo
// (10 s, 20 s, 40 s...), para no insistir sobre un proveedor que ya tiene problemas.
public record RetryPolicy(int maxAttempts, Duration initialDelay) {

    // Vacío: ya no quedan intentos.
    public Optional<Instant> nextAttempt(int attemptsMade, Instant now) {
        if (attemptsMade >= maxAttempts) {
            return Optional.empty();
        }
        return Optional.of(now.plus(initialDelay.multipliedBy(1L << (attemptsMade - 1))));
    }
}
