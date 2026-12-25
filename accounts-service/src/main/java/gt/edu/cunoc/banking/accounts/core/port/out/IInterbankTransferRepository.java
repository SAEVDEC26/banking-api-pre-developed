package gt.edu.cunoc.banking.accounts.core.port.out;

import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IInterbankTransferRepository {

    void add(InterbankTransfer transfer);

    void update(InterbankTransfer transfer);

    Optional<InterbankTransfer> findById(UUID id);

    // La bloquea hasta el final de la transacción: dos réplicas no la terminan a la vez.
    Optional<InterbankTransfer> findByIdForUpdate(UUID id);

    Optional<InterbankTransfer> findByIdempotencyKey(String idempotencyKey);

    // Las que ya tienen respuesta y les falta el último paso (SENT o COMPENSATING).
    List<PendingTransfer> findAnswered();

    // Las que siguen en FUNDS_HELD desde antes de ese momento.
    List<PendingTransfer> findUnansweredSince(Instant limit);

    // traceId de la petición original, para seguir la transferencia en los logs.
    record PendingTransfer(UUID id, String traceId) {
    }
}
