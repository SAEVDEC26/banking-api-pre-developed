package gt.edu.cunoc.banking.accounts.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

// Value object: sin identidad, inmutable; dos montos iguales son el mismo valor.
public record Money(BigDecimal amount) {

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        Objects.requireNonNull(amount, "El monto es obligatorio");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Un monto no puede ser negativo");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Un monto tiene como máximo dos decimales");
        }
        amount = amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    public Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    public Money minus(Money other) {
        return new Money(amount.subtract(other.amount));
    }

    public boolean isLessThan(Money other) {
        return amount.compareTo(other.amount) < 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }
}
