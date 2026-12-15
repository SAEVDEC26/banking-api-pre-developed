package gt.edu.cunoc.banking.notifications.infrastructure.persistence;

import gt.edu.cunoc.banking.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.banking.notifications.domain.Notification;
import org.springframework.stereotype.Component;

// Adaptador de salida: solo notifications lee y escribe la tabla notifications.
@Component
class NotificationPersistenceAdapter implements INotificationRepository {
    private final NotificationJpaRepository jpa;

    NotificationPersistenceAdapter(NotificationJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Notification save(Notification notification) {
        NotificationJpaEntity saved = jpa.save(NotificationPersistenceMapper.toEntity(notification));
        return NotificationPersistenceMapper.toDomain(saved);
    }
}
