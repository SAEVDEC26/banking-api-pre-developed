package gt.edu.cunoc.banking.accounts.usecases.getinterbank.core;

import gt.edu.cunoc.banking.accounts.core.exception.InterbankTransferNotFoundException;
import gt.edu.cunoc.banking.accounts.core.port.out.IInterbankTransferRepository;
import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class GetInterbankTransferUseCase {

    private final IInterbankTransferRepository transfers;

    GetInterbankTransferUseCase(IInterbankTransferRepository transfers) {
        this.transfers = transfers;
    }

    public InterbankTransfer execute(UUID id) {
        return transfers.findById(id).orElseThrow(InterbankTransferNotFoundException::new);
    }
}
