package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface MovementJpaRepository extends JpaRepository<MovementJpaEntity, Long> {

    Optional<MovementJpaEntity> findByIdempotencyKey(String idempotencyKey);
}
