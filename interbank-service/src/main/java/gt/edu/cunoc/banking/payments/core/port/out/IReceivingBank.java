package gt.edu.cunoc.banking.payments.core.port.out;

import gt.edu.cunoc.banking.payments.domain.BankAnswer;
import gt.edu.cunoc.banking.payments.domain.PaymentOrder;
import java.util.Optional;

// El otro banco. transferId viaja como referencia: repetir el envío de la misma orden no acredita dos veces.
public interface IReceivingBank {

    // Vacío: no hubo respuesta. No se sabe si recibió la orden, así que no se puede dar por rechazada.
    Optional<BankAnswer> send(PaymentOrder order);
}
