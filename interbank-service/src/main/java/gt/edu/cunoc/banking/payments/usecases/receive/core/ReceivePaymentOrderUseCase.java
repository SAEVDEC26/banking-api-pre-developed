package gt.edu.cunoc.banking.payments.usecases.receive.core;

import gt.edu.cunoc.banking.payments.core.port.out.IPaymentOrderRepository;
import gt.edu.cunoc.banking.payments.domain.PaymentOrder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Paso 1: guardar la orden. El envío va aparte (SendPaymentOrdersUseCase) porque llama a otro sistema y eso no
// puede hacerse dentro de la transacción que consume el evento.
@Service
public class ReceivePaymentOrderUseCase {

    private final IPaymentOrderRepository orders;

    ReceivePaymentOrderUseCase(IPaymentOrderRepository orders) {
        this.orders = orders;
    }

    @Transactional
    public void execute(PaymentOrder order) {
        orders.add(order);
    }
}
