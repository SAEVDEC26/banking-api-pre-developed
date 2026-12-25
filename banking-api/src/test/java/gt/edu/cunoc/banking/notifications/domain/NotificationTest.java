package gt.edu.cunoc.banking.notifications.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class NotificationTest {

    private static final Instant NOW = Instant.parse("2026-12-25T12:00:00Z");

    private final RetryPolicy policy = new RetryPolicy(3, Duration.ofSeconds(10));
    private final Notification notification = Notification.pending("ana@example.test", "BIENVENIDA", "Hola", "Texto");

    @Test
    void eachFailureDoublesTheWaitUntilItGivesUp() {
        notification.markFailed(policy, NOW);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.PENDIENTE);
        assertThat(notification.getNextAttemptAt()).isEqualTo(NOW.plusSeconds(10));

        notification.markFailed(policy, NOW);
        assertThat(notification.getNextAttemptAt()).isEqualTo(NOW.plusSeconds(20));

        notification.markFailed(policy, NOW);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FALLIDA);
        assertThat(notification.getNextAttemptAt()).isNull();
    }

    @Test
    void aSentNotificationHasNoNextAttempt() {
        notification.markFailed(policy, NOW);
        notification.markSent();

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.ENVIADA);
        assertThat(notification.getAttempts()).isEqualTo(2);
        assertThat(notification.getNextAttemptAt()).isNull();
    }
}
