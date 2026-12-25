package gt.edu.cunoc.banking.configuration;

import gt.edu.cunoc.banking.notifications.domain.RetryPolicy;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Tareas programadas y política de reintentos (el dominio no lee propiedades).
@Configuration
@EnableScheduling
class NotificationsConfiguration {

    @Bean
    RetryPolicy notificationRetryPolicy(
            @Value("${banking.notifications.retry.max-attempts}") int maxAttempts,
            @Value("${banking.notifications.retry.initial-delay}") Duration initialDelay) {
        return new RetryPolicy(maxAttempts, initialDelay);
    }
}
