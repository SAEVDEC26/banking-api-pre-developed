package gt.edu.cunoc.banking.accounts.domain;

import gt.edu.cunoc.banking.shared.errors.BusinessRuleException;

public class DailyWithdrawalLimitExceededException extends BusinessRuleException {

    public DailyWithdrawalLimitExceededException(Money max) {
        super("El retiro supera el límite diario de " + max.amount().toPlainString() + " " + max.currency());
    }
}
