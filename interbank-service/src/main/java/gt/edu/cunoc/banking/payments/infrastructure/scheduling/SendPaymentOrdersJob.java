package gt.edu.cunoc.banking.payments.infrastructure.scheduling;

import gt.edu.cunoc.banking.payments.usecases.send.core.SendPaymentOrdersUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class SendPaymentOrdersJob {

    private final SendPaymentOrdersUseCase useCase;

    SendPaymentOrdersJob(SendPaymentOrdersUseCase useCase) {
        this.useCase = useCase;
    }

    @Scheduled(fixedDelayString = "${banking.payments.send-interval}")
    void run() {
        useCase.execute();
    }
}
