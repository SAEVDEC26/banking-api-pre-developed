package gt.edu.cunoc.banking.notifications.core.readmodel;

import gt.edu.cunoc.banking.notifications.domain.Notification;
import java.util.List;

public record NotificationPage(List<Notification> content, int page, int size, long totalElements) {
}
