package gt.edu.cunoc.banking.notifications.core;

import gt.edu.cunoc.banking.notifications.core.port.out.INotificationRepository;
import gt.edu.cunoc.banking.notifications.domain.Notification;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

// Reintenta los avisos pendientes cuya hora ya llegó, cada uno en su propia transacción.
@Component
class NotificationRetryJob {

    private static final Logger log = LoggerFactory.getLogger(NotificationRetryJob.class);
    private static final int BATCH = 20;   // tope por vuelta

    private final INotificationRepository notifications;
    private final NotificationSender sender;
    private final TransactionOperations transactions;

    NotificationRetryJob(INotificationRepository notifications, NotificationSender sender,
            TransactionOperations transactions) {
        this.notifications = notifications;
        this.sender = sender;
        this.transactions = transactions;
    }

    @Scheduled(fixedDelayString = "${banking.notifications.retry.poll-interval}")
    void retryDue() {
        int sent = 0;
        while (sent < BATCH && Boolean.TRUE.equals(transactions.execute(status -> retryNext()))) {
            sent++;
        }
    }

    private boolean retryNext() {
        Optional<Notification> due = notifications.lockNextDue(Instant.now());
        due.ifPresent(notification -> {
            sender.attempt(notification);
            log.info("Notificación {}: intento {}, {}", notification.getId(), notification.getAttempts(),
                notification.getStatus());
        });
        return due.isPresent();
    }
}
