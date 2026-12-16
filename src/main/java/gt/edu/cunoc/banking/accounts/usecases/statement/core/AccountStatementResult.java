package gt.edu.cunoc.banking.accounts.usecases.statement.core;

import gt.edu.cunoc.banking.accounts.core.readmodel.StatementLine;
import java.time.LocalDate;
import java.util.List;

public record AccountStatementResult(Long accountId, LocalDate from, LocalDate to, List<StatementLine> lines) {
}
