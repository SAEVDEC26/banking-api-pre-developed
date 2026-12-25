package gt.edu.cunoc.banking.accounts.domain;

// Value object: lo máximo que se puede retirar de una cuenta en un día del banco, en la moneda de la cuenta.
public record DailyWithdrawalLimit(Money max) {

    public void requireWithin(Money withdrawnToday, Money amount) {
        if (max.isLessThan(withdrawnToday.plus(amount))) {
            throw new DailyWithdrawalLimitExceededException(max);
        }
    }
}
