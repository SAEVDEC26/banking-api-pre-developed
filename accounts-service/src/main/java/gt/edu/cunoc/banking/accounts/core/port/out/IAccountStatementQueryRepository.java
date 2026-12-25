package gt.edu.cunoc.banking.accounts.core.port.out;

import gt.edu.cunoc.banking.accounts.core.readmodel.StatementLine;
import java.time.OffsetDateTime;
import java.util.List;

public interface IAccountStatementQueryRepository {

    // Movimientos de la cuenta con occurredAt en [from, to), ordenados por fecha.
    List<StatementLine> findLines(Long accountId, OffsetDateTime from, OffsetDateTime to);
}
