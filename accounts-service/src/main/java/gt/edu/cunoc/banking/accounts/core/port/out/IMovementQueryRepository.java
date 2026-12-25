package gt.edu.cunoc.banking.accounts.core.port.out;

import gt.edu.cunoc.banking.accounts.domain.Movement;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface IMovementQueryRepository {

    Optional<Movement> findByIdempotencyKey(String idempotencyKey);

    // Suma de los retiros de la cuenta desde ese instante; 0 si no hay.
    BigDecimal totalWithdrawnSince(Long accountId, Instant from);
}
