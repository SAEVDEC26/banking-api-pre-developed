package gt.edu.cunoc.banking.shared.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.banking.RabbitTestConfiguration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.json.JsonMapper;

// Con RabbitMQ de verdad: un mensaje que agota los reintentos no se pierde, queda en la cola <cola>.dlq.
@SpringBootTest(properties = {"banking.messaging.enabled=true",
    "spring.rabbitmq.listener.simple.retry.enabled=true",
    "spring.rabbitmq.listener.simple.retry.max-retries=1",
    "spring.rabbitmq.listener.simple.retry.initial-interval=100ms",
    "spring.rabbitmq.listener.simple.default-requeue-rejected=false"})
@Import({RabbitTestConfiguration.class, DeadLetterIT.FailingConsumer.class})
class DeadLetterIT {

    @TestConfiguration
    static class FailingConsumer {

        private final AtomicInteger attempts = new AtomicInteger();

        @Bean
        Declarables failingQueue() {
            return MessagingConfiguration.subscription("prueba.fallos", "account.failed");
        }

        @RabbitListener(queues = "prueba.fallos")
        void on(EventEnvelope event) {
            attempts.incrementAndGet();
            throw new IllegalStateException("fallo simulado");
        }
    }

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private AmqpAdmin broker;

    @Autowired
    private JsonMapper json;

    @Autowired
    private FailingConsumer consumer;

    @Autowired
    private List<Declarables> subscriptions;

    @Test
    void aMessageThatKeepsFailingEndsInTheDeadLetterQueue() {
        EventEnvelope event = new EventEnvelope(UUID.randomUUID(), "AccountFailed", 1, Instant.now(), "traza",
            "cajero", json.createObjectNode());

        rabbit.convertAndSend(MessagingConfiguration.EXCHANGE, "account.failed", event);

        Message dead = rabbit.receive("prueba.fallos.dlq", 15_000);
        assertThat(dead).isNotNull();
        assertThat(new String(dead.getBody())).contains(event.eventId().toString());
        Map<String, ?> death = dead.getMessageProperties().getXDeathHeader().getFirst();
        assertThat(death.get("queue")).hasToString("prueba.fallos");
        assertThat(death.get("reason")).hasToString("rejected");
        assertThat(consumer.attempts).hasValue(2);   // la entrega y un reintento
    }

    @Test
    void everyConsumerQueueHasItsDeadLetterQueue() {
        List<String> queues = subscriptions.stream()
            .flatMap(subscription -> subscription.getDeclarablesByType(Queue.class).stream())
            .map(Queue::getName).filter(name -> !name.endsWith(".dlq")).toList();

        assertThat(queues).hasSizeGreaterThan(1)   // la de esta prueba y las del servicio
            .allSatisfy(name -> assertThat(broker.getQueueInfo(name + ".dlq")).isNotNull());
    }
}
