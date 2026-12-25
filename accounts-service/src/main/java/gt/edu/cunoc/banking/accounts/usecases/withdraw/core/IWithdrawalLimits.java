package gt.edu.cunoc.banking.accounts.usecases.withdraw.core;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.domain.DailyWithdrawalLimit;

// Puerto de salida del retiro: el límite es una política del banco que cambia sin tocar el código.
public interface IWithdrawalLimits {

    DailyWithdrawalLimit dailyLimitFor(Currency currency);
}
