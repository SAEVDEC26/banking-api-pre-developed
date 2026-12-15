package gt.edu.cunoc.banking.notifications.core.port.out;

import gt.edu.cunoc.banking.notifications.domain.Notification;

public interface INotificationRepository {

    Notification save(Notification notification);
}
