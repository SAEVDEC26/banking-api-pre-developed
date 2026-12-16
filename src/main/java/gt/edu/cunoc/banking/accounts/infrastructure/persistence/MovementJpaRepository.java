package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface MovementJpaRepository extends JpaRepository<MovementJpaEntity, Long> {
}
