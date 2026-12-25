package gt.edu.cunoc.banking.accounts.infrastructure.limits;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.domain.DailyWithdrawalLimit;
import gt.edu.cunoc.banking.accounts.domain.Money;
import gt.edu.cunoc.banking.accounts.usecases.withdraw.core.IWithdrawalLimits;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

// Adaptador: lee el límite diario de la configuración en cada retiro.
@Component
@EnableConfigurationProperties(WithdrawalLimitSettings.class)
class ConfiguredWithdrawalLimits implements IWithdrawalLimits {

    private final WithdrawalLimitSettings settings;

    ConfiguredWithdrawalLimits(WithdrawalLimitSettings settings) {
        this.settings = settings;
    }

    @Override
    public DailyWithdrawalLimit dailyLimitFor(Currency currency) {
        BigDecimal max = settings.getDailyLimit().get(currency);
        if (max == null) {
            throw new IllegalStateException("Falta banking.withdrawals.daily-limit." + currency);
        }
        return new DailyWithdrawalLimit(new Money(max, currency));
    }
}
