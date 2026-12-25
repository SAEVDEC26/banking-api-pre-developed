package gt.edu.cunoc.banking.accounts.usecases.statement.core;

import java.time.LocalDate;

public record AccountStatementQuery(Long accountId, LocalDate from, LocalDate to) {
}
