package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.core.port.out.IMovementRepository;
import gt.edu.cunoc.banking.accounts.domain.Movement;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Adaptador de salida: guarda movimientos con Spring Data JPA.
@Component
class MovementPersistenceAdapter implements IMovementRepository {

    private final MovementJpaRepository movements;

    MovementPersistenceAdapter(MovementJpaRepository movements) {
        this.movements = movements;
    }

    // Se une a la transacción del UseCase cuando existe.
    @Override
    @Transactional
    public Movement save(Movement movement) {
        return MovementPersistenceMapper.toDomain(movements.save(MovementPersistenceMapper.toEntity(movement)));
    }
}
