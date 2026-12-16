package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface AccountJpaRepository extends JpaRepository<AccountJpaEntity, Long> {

    List<AccountJpaEntity> findAllByCustomer_IdOrderByIdAsc(Long customerId);
}
