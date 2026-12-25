package gt.edu.cunoc.banking.accounts.usecases.settleinterbank.core;

import gt.edu.cunoc.banking.accounts.core.exception.InterbankTransferNotFoundException;
import gt.edu.cunoc.banking.accounts.core.port.out.IInterbankTransferRepository;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// SAGA, paso 2: anota lo que contestó el otro banco. El último paso lo da SettleInterbankTransfersUseCase.
@Service
public class RecordBankAnswerUseCase {

    private static final Logger log = LoggerFactory.getLogger(RecordBankAnswerUseCase.class);

    private final IInterbankTransferRepository transfers;

    RecordBankAnswerUseCase(IInterbankTransferRepository transfers) {
        this.transfers = transfers;
    }

    @Transactional
    public void execute(UUID transferId, boolean accepted, String reason) {
        InterbankTransfer transfer = transfers.findByIdForUpdate(transferId)
            .orElseThrow(InterbankTransferNotFoundException::new);
        if (transfer.answered(accepted, reason, Instant.now())) {
            transfers.update(transfer);
            log.info("Transferencia {}: {}", transferId, transfer.getStatus());
        } else {
            log.info("Transferencia {}: ya tenía respuesta, se ignora", transferId);
        }
    }
}
