package gt.edu.cunoc.banking.shared.messaging;

import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

// Un solo exchange para todo el banco. Es de tipo topic: entrega cada mensaje a las colas cuyo patrón
// coincide con su routing key. Quien publica no sabe qué colas existen.
@Configuration
public class MessagingConfiguration {

    public static final String EXCHANGE = "banking.events";

    @Bean
    TopicExchange bankingEvents() {
        return new TopicExchange(EXCHANGE, true, false);   // durable: sobrevive a un reinicio del broker
    }

    // Los mensajes viajan como JSON, no como objetos serializados de Java.
    @Bean
    JacksonJsonMessageConverter eventMessageConverter(JsonMapper json) {
        return new JacksonJsonMessageConverter(json);
    }

    // Cola durable de un consumidor, suscrita a los patrones que le interesan.
    public static Declarables subscription(String queue, String... patterns) {
        List<Declarable> declared = new ArrayList<>();
        declared.add(QueueBuilder.durable(queue).build());
        for (String pattern : patterns) {
            declared.add(new Binding(queue, Binding.DestinationType.QUEUE, EXCHANGE, pattern, null));
        }
        return new Declarables(declared);
    }
}
