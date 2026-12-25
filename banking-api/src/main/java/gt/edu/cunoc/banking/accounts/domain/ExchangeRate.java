package gt.edu.cunoc.banking.accounts.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

// Value object: una unidad de 'from' vale 'rate' unidades de 'to' en la fecha 'date'.
public record ExchangeRate(Currency from, Currency to, BigDecimal rate, LocalDate date) {

    public ExchangeRate {
        Objects.requireNonNull(from, "La moneda de origen es obligatoria");
        Objects.requireNonNull(to, "La moneda de destino es obligatoria");
        Objects.requireNonNull(rate, "La tasa es obligatoria");
        Objects.requireNonNull(date, "La fecha de la tasa es obligatoria");
        if (rate.signum() <= 0) {
            throw new IllegalArgumentException("La tasa de cambio debe ser mayor que cero");
        }
    }

    // Convierte y redondea a centavos con redondeo bancario (HALF_EVEN): los empates no favorecen
    // siempre al mismo lado.
    public Money convert(Money money) {
        if (money.currency() != from) {
            throw new IllegalArgumentException("La tasa convierte " + from + ", no " + money.currency());
        }
        BigDecimal converted = money.amount().multiply(rate).setScale(2, RoundingMode.HALF_EVEN);
        if (converted.signum() == 0) {
            throw new AmountTooSmallToConvertException();
        }
        return new Money(converted, to);
    }
}
