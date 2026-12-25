package gt.edu.cunoc.banking.accounts.usecases.transfer.core;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.domain.ExchangeRate;

// Puerto de salida de la transferencia: el tipo de cambio viene de un servicio externo.
// Solo lo usa este caso de uso, por eso vive en su slice y no en accounts/core/port/out.
public interface IExchangeRateProvider {

    // Lanza ExchangeRateUnavailableException si el proveedor no responde a tiempo o responde con error.
    ExchangeRate currentRate(Currency from, Currency to);
}
