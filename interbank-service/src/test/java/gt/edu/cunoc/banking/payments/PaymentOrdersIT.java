package gt.edu.cunoc.banking.payments;

import static org.assertj.core.api.Assertions.assertThat;

import gt.edu.cunoc.banking.payments.domain.PaymentOrder;
import gt.edu.cunoc.banking.payments.usecases.receive.core.ReceivePaymentOrderUseCase;
import gt.edu.cunoc.banking.payments.usecases.send.core.SendPaymentOrdersUseCase;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class PaymentOrdersIT {

    @Autowired
    private ReceivePaymentOrderUseCase receive;

    @Autowired
    private SendPaymentOrdersUseCase send;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void publishesTheAnswerOfTheOtherBankOnce() {
        PaymentOrder accepted = order("1234567890");
        PaymentOrder rejected = order("1234560000");
        receive.execute(accepted);
        receive.execute(accepted);   // la misma transferencia no crea dos órdenes
        receive.execute(rejected);

        send.execute();
        send.execute();

        assertThat(eventsOf(accepted)).containsExactly("TransferAccepted");
        assertThat(eventsOf(rejected)).containsExactly("TransferRejected");
    }

    // Sin respuesta no se sabe si el otro banco recibió la orden: ni aceptada ni rechazada.
    @Test
    void anUnansweredOrderStaysPending() {
        PaymentOrder ignored = order("1234569999");
        receive.execute(ignored);

        send.execute();

        assertThat(eventsOf(ignored)).isEmpty();
        assertThat(jdbc.sql("SELECT status FROM payment_orders WHERE transfer_id = :id")
            .param("id", ignored.transferId()).query(String.class).single()).isEqualTo("PENDING");
        // Espera su siguiente intento: no ocupa el lugar de las órdenes nuevas.
        assertThat(jdbc.sql("SELECT COUNT(*) FROM payment_orders WHERE transfer_id = :id AND next_attempt_at > received_at")
            .param("id", ignored.transferId()).query(Long.class).single()).isEqualTo(1);
    }

    private static PaymentOrder order(String account) {
        return new PaymentOrder(UUID.randomUUID(), "BANCOX", account, new BigDecimal("50.00"), "GTQ", "traza-orden");
    }

    private List<String> eventsOf(PaymentOrder order) {
        return jdbc.sql("SELECT event_type FROM outbox_events WHERE envelope LIKE :id")
            .param("id", "%" + order.transferId() + "%").query(String.class).list();
    }
}
