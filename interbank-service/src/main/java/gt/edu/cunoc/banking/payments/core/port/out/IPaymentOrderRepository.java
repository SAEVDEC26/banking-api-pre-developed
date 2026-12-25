package gt.edu.cunoc.banking.payments.core.port.out;

import gt.edu.cunoc.banking.payments.domain.BankAnswer;
import gt.edu.cunoc.banking.payments.domain.PaymentOrder;
import java.util.List;
import java.util.UUID;

public interface IPaymentOrderRepository {

    // Si la orden ya existe, no hace nada.
    void add(PaymentOrder order);

    // Las que ya toca enviar: una orden sin respuesta espera su siguiente intento.
    List<PaymentOrder> findPending();

    void retryLater(UUID transferId);

    // Devuelve false si la orden ya tenía respuesta.
    boolean answer(UUID transferId, BankAnswer answer);
}
