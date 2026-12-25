package gt.edu.cunoc.banking.notifications.infrastructure.persistence;

import gt.edu.cunoc.banking.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.banking.notifications.core.readmodel.NotificationPage;
import gt.edu.cunoc.banking.notifications.domain.Notification;
import gt.edu.cunoc.banking.notifications.domain.NotificationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
        return jpa.save(new NotificationJpaEntity(notification)).toDomain();
    }

    @Override
    public Optional<Notification> lockNextDue(Instant now) {
        return jpa.findFirstByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            NotificationStatus.PENDIENTE, now).map(NotificationJpaEntity::toDomain);
    }

    @Override
    public NotificationPage find(String recipient, NotificationStatus status, int page, int size) {
        Page<NotificationJpaEntity> found = jpa.search(recipient == null ? "" : recipient,
            status == null ? List.of(NotificationStatus.values()) : List.of(status),
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new NotificationPage(found.stream().map(NotificationJpaEntity::toDomain).toList(),
            page, size, found.getTotalElements());
    }
}
