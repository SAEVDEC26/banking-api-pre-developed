package gt.edu.cunoc.banking.accounts.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

// Value object: sin identidad, inmutable; dos montos con la misma cantidad y moneda son el mismo valor.
// Invariante: solo se suman, restan o comparan montos de la misma moneda.
public record Money(BigDecimal amount, Currency currency) {

    public Money {
        Objects.requireNonNull(amount, "El monto es obligatorio");
        Objects.requireNonNull(currency, "La moneda es obligatoria");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Un monto no puede ser negativo");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Un monto tiene como máximo dos decimales");
        }
        amount = amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money minus(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public boolean isLessThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) < 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    private void requireSameCurrency(Money other) {
        if (currency != other.currency) {
            throw new IllegalArgumentException(
                "No se pueden operar montos en " + currency + " y " + other.currency);
        }
    }
}
