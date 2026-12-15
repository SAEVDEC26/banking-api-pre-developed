package gt.edu.cunoc.banking.notifications.infrastructure.persistence;

import gt.edu.cunoc.banking.notifications.domain.Notification;

final class NotificationPersistenceMapper {
    private NotificationPersistenceMapper() { }

    static NotificationJpaEntity toEntity(Notification n) {
        return new NotificationJpaEntity(n.getId(), n.getRecipient(), n.getKind(), n.getStatus(),
            n.getAttempts(), n.getCreatedAt());
    }

    static Notification toDomain(NotificationJpaEntity e) {
        return new Notification(e.getId(), e.getRecipient(), e.getKind(), e.getStatus(),
            e.getAttempts(), e.getCreatedAt());
    }
}
