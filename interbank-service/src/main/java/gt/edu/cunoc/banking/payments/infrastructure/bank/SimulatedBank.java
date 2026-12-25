package gt.edu.cunoc.banking.payments.infrastructure.bank;

import gt.edu.cunoc.banking.payments.core.port.out.IReceivingBank;
import gt.edu.cunoc.banking.payments.domain.BankAnswer;
import gt.edu.cunoc.banking.payments.domain.PaymentOrder;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Banco simulado. Los fallos son deterministas (según el número de cuenta) y solo se configuran en el perfil demo.
@Component
class SimulatedBank implements IReceivingBank {

    private final String rejects;
    private final String ignores;

    SimulatedBank(@Value("${banking.simulated-bank.rejects-accounts-ending:}") String rejects,
            @Value("${banking.simulated-bank.ignores-accounts-ending:}") String ignores) {
        this.rejects = rejects;
        this.ignores = ignores;
    }

    @Override
    public Optional<BankAnswer> send(PaymentOrder order) {
        if (endsWith(order, ignores)) {
            return Optional.empty();
        }
        return Optional.of(endsWith(order, rejects)
            ? BankAnswer.reject("La cuenta de destino no existe")
            : BankAnswer.accept());
    }

    private static boolean endsWith(PaymentOrder order, String suffix) {
        return !suffix.isBlank() && order.targetAccount().endsWith(suffix);
    }
}
