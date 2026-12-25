package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.domain.OperationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface MovementJpaRepository extends JpaRepository<MovementJpaEntity, Long> {

    Optional<MovementJpaEntity> findByIdempotencyKey(String idempotencyKey);

    @Query("""
        SELECT COALESCE(SUM(m.amount), 0) FROM MovementJpaEntity m
        WHERE m.accountId = :accountId AND m.operation = :operation AND m.occurredAt >= :from
        """)
    BigDecimal sumSince(@Param("accountId") Long accountId, @Param("operation") OperationType operation,
        @Param("from") Instant from);
}
