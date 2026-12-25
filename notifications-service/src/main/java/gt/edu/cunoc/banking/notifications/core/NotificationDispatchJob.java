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

// Envía los avisos pendientes cuya hora ya llegó: los nuevos y los que toca reintentar, cada uno en su transacción.
@Component
class NotificationDispatchJob {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatchJob.class);
    private static final int BATCH = 20;   // tope por vuelta

    private final INotificationRepository notifications;
    private final NotificationSender sender;
    private final TransactionOperations transactions;

    NotificationDispatchJob(INotificationRepository notifications, NotificationSender sender,
            TransactionOperations transactions) {
        this.notifications = notifications;
        this.sender = sender;
        this.transactions = transactions;
    }

    @Scheduled(fixedDelayString = "${banking.notifications.retry.poll-interval}")
    void dispatchDue() {
        int sent = 0;
        while (sent < BATCH && Boolean.TRUE.equals(transactions.execute(status -> dispatchNext()))) {
            sent++;
        }
    }

    private boolean dispatchNext() {
        Optional<Notification> due = notifications.lockNextDue(Instant.now());
        due.ifPresent(notification -> {
            sender.attempt(notification);
            log.info("Notificación {}: intento {}, {}", notification.getId(), notification.getAttempts(),
                notification.getStatus());
        });
        return due.isPresent();
    }
}
