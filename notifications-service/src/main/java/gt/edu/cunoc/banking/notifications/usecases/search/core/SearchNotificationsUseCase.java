package gt.edu.cunoc.banking.notifications.usecases.search.core;

import gt.edu.cunoc.banking.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.banking.notifications.core.readmodel.NotificationPage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SearchNotificationsUseCase {

    private final INotificationRepository notifications;

    public SearchNotificationsUseCase(INotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public NotificationPage execute(SearchNotificationsQuery query) {
        return notifications.find(query.recipient(), query.status(), query.page(), query.size());
    }
}
