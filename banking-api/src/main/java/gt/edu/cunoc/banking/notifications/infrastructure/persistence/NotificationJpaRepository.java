package gt.edu.cunoc.banking.notifications.infrastructure.persistence;

import gt.edu.cunoc.banking.notifications.domain.NotificationStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

interface NotificationJpaRepository extends JpaRepository<NotificationJpaEntity, Long> {

    // -2 es SKIP LOCKED en Hibernate: SELECT ... FOR UPDATE SKIP LOCKED.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    Optional<NotificationJpaEntity> findFirstByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
        NotificationStatus status, Instant now);

    @Query("""
        SELECT n FROM NotificationJpaEntity n
        WHERE (:recipient = '' OR n.recipient = :recipient) AND n.status IN :statuses
        """)
    Page<NotificationJpaEntity> search(@Param("recipient") String recipient,
        @Param("statuses") Collection<NotificationStatus> statuses, Pageable pageable);
}
