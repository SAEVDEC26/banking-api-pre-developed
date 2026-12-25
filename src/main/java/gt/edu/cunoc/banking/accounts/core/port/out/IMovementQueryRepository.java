package gt.edu.cunoc.banking.accounts.core.port.out;

import gt.edu.cunoc.banking.accounts.domain.Movement;
import java.util.Optional;

public interface IMovementQueryRepository {

    Optional<Movement> findByIdempotencyKey(String idempotencyKey);
}
