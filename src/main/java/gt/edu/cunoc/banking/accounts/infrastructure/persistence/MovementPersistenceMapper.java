package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.domain.Movement;

final class MovementPersistenceMapper {

    private MovementPersistenceMapper() { }

    static MovementJpaEntity toEntity(Movement movement) {
        return new MovementJpaEntity(movement.getId(), movement.getTransferId(), movement.getAccountId(),
            movement.getType(), movement.getAmount(), movement.getExchangeRate(), movement.getOccurredAt());
    }

    static Movement toDomain(MovementJpaEntity entity) {
        return new Movement(entity.getId(), entity.getTransferId(), entity.getAccountId(),
            entity.getType(), entity.getAmount(), entity.getExchangeRate(), entity.getOccurredAt());
    }
}
