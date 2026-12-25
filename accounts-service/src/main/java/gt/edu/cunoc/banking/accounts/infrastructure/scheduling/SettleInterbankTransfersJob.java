package gt.edu.cunoc.banking.accounts.infrastructure.scheduling;

import gt.edu.cunoc.banking.accounts.usecases.settleinterbank.core.SettleInterbankTransfersUseCase;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class SettleInterbankTransfersJob {

    private final SettleInterbankTransfersUseCase useCase;
    private final Duration answerTimeout;

    SettleInterbankTransfersJob(SettleInterbankTransfersUseCase useCase,
            @Value("${banking.interbank.answer-timeout}") Duration answerTimeout) {
        this.useCase = useCase;
        this.answerTimeout = answerTimeout;
    }

    @Scheduled(fixedDelayString = "${banking.interbank.settle-interval}")
    void run() {
        useCase.execute(answerTimeout);
    }
}
