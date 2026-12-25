package gt.edu.cunoc.banking.accounts.core.moduleapi;

import gt.edu.cunoc.banking.shared.events.DomainEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InterbankTransferCancelled(UUID transferId, Long accountId, Long holderId, BigDecimal amount,
        String currency, String reason, Instant occurredAt) implements DomainEvent {
}
