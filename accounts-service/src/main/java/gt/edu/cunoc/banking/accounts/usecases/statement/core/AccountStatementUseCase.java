package gt.edu.cunoc.banking.accounts.usecases.statement.core;

import gt.edu.cunoc.banking.accounts.core.exception.AccountNotFoundException;
import gt.edu.cunoc.banking.accounts.core.exception.InvalidDateRangeException;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountQueryRepository;
import gt.edu.cunoc.banking.accounts.core.port.out.IAccountStatementQueryRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "estado de cuenta": comprueba la cuenta y el rango, y delega el SQL en el puerto.
@Service
public class AccountStatementUseCase {

    // Los días del estado de cuenta son días del banco.
    private static final ZoneId BANK_ZONE = ZoneId.of("America/Guatemala");

    private final IAccountQueryRepository accounts;
    private final IAccountStatementQueryRepository statements;

    public AccountStatementUseCase(IAccountQueryRepository accounts, IAccountStatementQueryRepository statements) {
        this.accounts = accounts;
        this.statements = statements;
    }

    @Transactional(readOnly = true)
    public AccountStatementResult execute(AccountStatementQuery query) {
        if (query.from().isAfter(query.to())) {
            throw new InvalidDateRangeException();
        }
        if (!accounts.existsById(query.accountId())) {
            throw new AccountNotFoundException();
        }
        // Rango semiabierto [from, to + 1 día): incluye todo el último día.
        OffsetDateTime start = startOf(query.from());
        OffsetDateTime end = startOf(query.to().plusDays(1));
        return new AccountStatementResult(query.accountId(), query.from(), query.to(),
            statements.findLines(query.accountId(), start, end));
    }

    private static OffsetDateTime startOf(LocalDate day) {
        return day.atStartOfDay(BANK_ZONE).toOffsetDateTime();
    }
}
