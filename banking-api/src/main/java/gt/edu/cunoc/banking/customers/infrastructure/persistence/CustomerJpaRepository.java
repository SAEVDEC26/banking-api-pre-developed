package gt.edu.cunoc.banking.customers.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface CustomerJpaRepository extends JpaRepository<CustomerJpaEntity, Long> {

    boolean existsByEmail(String email);

    Page<CustomerJpaEntity> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
