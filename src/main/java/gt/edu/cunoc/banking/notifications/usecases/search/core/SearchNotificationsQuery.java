package gt.edu.cunoc.banking.notifications.usecases.search.core;

import gt.edu.cunoc.banking.notifications.domain.NotificationStatus;

public record SearchNotificationsQuery(String recipient, NotificationStatus status, int page, int size) {
}
