package gt.edu.cunoc.banking.accounts.domain;

import gt.edu.cunoc.banking.shared.errors.BusinessRuleException;

// La lanza ExchangeRate: un monto que al convertirse queda en 0.00 no se puede acreditar.
public class AmountTooSmallToConvertException extends BusinessRuleException {

    public AmountTooSmallToConvertException() {
        super("El monto convertido a la moneda de destino es menor que 0.01");
    }
}
