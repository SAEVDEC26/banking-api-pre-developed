package gt.edu.cunoc.banking.notifications.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface NotificationJpaRepository extends JpaRepository<NotificationJpaEntity, Long> {
}
