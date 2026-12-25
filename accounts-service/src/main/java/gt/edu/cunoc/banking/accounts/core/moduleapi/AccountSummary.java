package gt.edu.cunoc.banking.accounts.core.moduleapi;

import java.math.BigDecimal;

// Lo que accounts publica de una cuenta; el tipo y la moneda viajan como texto para no exponer los enum del dominio.
public record AccountSummary(Long id, String type, BigDecimal balance, String currency, String status) {
}
