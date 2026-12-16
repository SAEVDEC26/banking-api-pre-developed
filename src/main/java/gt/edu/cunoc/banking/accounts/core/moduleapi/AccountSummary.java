package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.math.BigDecimal;

// Lo que accounts publica de una cuenta; el tipo viaja como texto para no exponer el enum del dominio.
public record AccountSummary(Long id, String type, BigDecimal balance) {
}
