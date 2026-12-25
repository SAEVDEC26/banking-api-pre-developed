package gt.edu.cunoc.banking.accounts.infrastructure.exchangerate;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

// banking.exchange-rate.*: dónde está el servicio de tipo de cambio y cuánto se le espera.
@ConfigurationProperties("banking.exchange-rate")
record ExchangeRateSettings(String baseUrl, Duration connectTimeout, Duration readTimeout) {
}
