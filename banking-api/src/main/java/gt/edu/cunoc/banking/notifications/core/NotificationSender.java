package gt.edu.cunoc.banking.notifications.core;

import gt.edu.cunoc.banking.notifications.core.port.out.IEmailSender;
import gt.edu.cunoc.banking.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.banking.notifications.domain.Notification;
import gt.edu.cunoc.banking.notifications.domain.RetryPolicy;
import java.time.Instant;
import org.springframework.stereotype.Component;

// Intenta un envío y anota el resultado. Lo usan el suscriptor (primer intento) y el reintento programado.
@Component
public class NotificationSender {

    private final INotificationRepository notifications;
    private final IEmailSender emailSender;
    private final RetryPolicy retryPolicy;

    NotificationSender(INotificationRepository notifications, IEmailSender emailSender, RetryPolicy retryPolicy) {
        this.notifications = notifications;
        this.emailSender = emailSender;
        this.retryPolicy = retryPolicy;
    }

    public void attempt(Notification notification) {
        try {
            emailSender.send(notification.getRecipient(), notification.getSubject(), notification.getBody());
            notification.markSent();
        } catch (RuntimeException failure) {
            notification.markFailed(retryPolicy, Instant.now());
        }
        notifications.save(notification);
    }
}
