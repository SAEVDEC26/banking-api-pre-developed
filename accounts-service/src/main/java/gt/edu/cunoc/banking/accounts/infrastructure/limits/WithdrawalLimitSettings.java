package gt.edu.cunoc.banking.accounts.infrastructure.limits;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

// banking.withdrawals.daily-limit.<moneda>. Con setters, y no como record, para que sus valores se puedan
// volver a enlazar mientras la aplicación se ejecuta.
@ConfigurationProperties("banking.withdrawals")
class WithdrawalLimitSettings {

    private Map<Currency, BigDecimal> dailyLimit = new EnumMap<>(Currency.class);

    public Map<Currency, BigDecimal> getDailyLimit() { return dailyLimit; }
    public void setDailyLimit(Map<Currency, BigDecimal> dailyLimit) { this.dailyLimit = dailyLimit; }
}
