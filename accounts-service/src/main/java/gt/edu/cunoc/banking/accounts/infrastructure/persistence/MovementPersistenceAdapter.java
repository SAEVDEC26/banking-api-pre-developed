package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.core.port.out.IMovementQueryRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IMovementRepository;
import gt.edu.cunoc.banking.accounts.domain.Movement;
import gt.edu.cunoc.banking.accounts.domain.OperationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Adaptador de salida: guarda y consulta movimientos con Spring Data JPA.
@Component
class MovementPersistenceAdapter implements IMovementRepository, IMovementQueryRepository {
    private final MovementJpaRepository movements;

    MovementPersistenceAdapter(MovementJpaRepository movements) {
        this.movements = movements;
    }

    // Se une a la transacción del UseCase cuando existe.
    @Override
    @Transactional
    public Movement save(Movement movement) {
        return movements.save(new MovementJpaEntity(movement)).toDomain();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Movement> findByIdempotencyKey(String idempotencyKey) {
        return movements.findByIdempotencyKey(idempotencyKey).map(MovementJpaEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal totalWithdrawnSince(Long accountId, Instant from) {
        return movements.sumSince(accountId, OperationType.WITHDRAWAL, from);
    }
}
