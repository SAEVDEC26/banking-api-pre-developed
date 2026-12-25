package gt.edu.cunoc.banking.accounts.infrastructure.exchangerate;

import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.domain.ExchangeRate;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.ExchangeRateUnavailableException;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.IExchangeRateProvider;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Adaptador de salida: implementa el puerto con la API HTTP de Frankfurter (https://frankfurter.dev).
// Traduce cualquier falla técnica (tiempo agotado, conexión rechazada, 4xx/5xx, cuerpo inválido)
// a ExchangeRateUnavailableException: el caso de uso no conoce HTTP.
@Component
@EnableConfigurationProperties(ExchangeRateSettings.class)
class FrankfurterExchangeRateAdapter implements IExchangeRateProvider {

    private static final Logger log = LoggerFactory.getLogger(FrankfurterExchangeRateAdapter.class);

    private final RestClient client;

    FrankfurterExchangeRateAdapter(RestClient.Builder builder, ExchangeRateSettings settings) {
        // Límites de espera propios de este cliente: un proveedor lento no retiene el hilo de la petición.
        HttpClientSettings timeouts = HttpClientSettings.defaults()
            .withTimeouts(settings.connectTimeout(), settings.readTimeout());
        this.client = builder
            .baseUrl(settings.baseUrl())
            .requestFactory(ClientHttpRequestFactoryBuilder.jdk().build(timeouts))
            .build();
    }

    @Override
    public ExchangeRate currentRate(Currency from, Currency to) {
        try {
            FrankfurterRate body = client.get()
                .uri("/v2/rate/{from}/{to}", from, to)
                .retrieve()                      // 4xx y 5xx se convierten en RestClientResponseException
                .body(FrankfurterRate.class);
            if (body == null || body.rate() == null || body.date() == null) {
                throw new ExchangeRateUnavailableException();
            }
            return new ExchangeRate(from, to, body.rate(), body.date());
        } catch (RestClientException ex) {   // incluye ResourceAccessException: tiempo agotado o sin conexión
            log.warn("Tipo de cambio {} -> {} no disponible: {}", from, to, ex.getMessage());
            throw new ExchangeRateUnavailableException();
        }
    }

    // Respuesta de GET /v2/rate/USD/GTQ: {"date":"2026-12-18","base":"USD","quote":"GTQ","rate":7.6421}
    private record FrankfurterRate(LocalDate date, String base, String quote, BigDecimal rate) {
    }
}
