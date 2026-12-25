package gt.edu.cunoc.banking.accounts.usecases.requestinterbank.core;

import gt.edu.cunoc.banking.accounts.domain.InterbankTransfer;

// replayed: la clave ya se había usado para esta misma petición y no se retuvo nada más.
public record RequestInterbankTransferResult(InterbankTransfer transfer, boolean replayed) {
}
