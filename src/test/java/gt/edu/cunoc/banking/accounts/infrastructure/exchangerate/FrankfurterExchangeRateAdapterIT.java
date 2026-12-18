package gt.edu.cunoc.banking.accounts.infrastructure.exchangerate;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import gt.edu.cunoc.banking.accounts.domain.ExchangeRate;
import gt.edu.cunoc.banking.accounts.usecases.transfer.core.ExchangeRateUnavailableException;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

// Prueba del adaptador contra un servidor HTTP real (WireMock) en un puerto libre; sin contexto de Spring.
// Es *IT porque abre sockets y mide tiempos de espera reales.
class FrankfurterExchangeRateAdapterIT {

    @RegisterExtension
    static WireMockExtension frankfurter = WireMockExtension.newInstance()
        .options(wireMockConfig().dynamicPort())
        .build();

    // La primera petición de la JVM tarda cerca de un segundo (carga de clases): los casos normales usan
    // un tiempo holgado y solo el caso lento usa uno corto.
    private FrankfurterExchangeRateAdapter adapter() {
        return adapter(Duration.ofSeconds(5));
    }

    private FrankfurterExchangeRateAdapter adapter(Duration readTimeout) {
        return new FrankfurterExchangeRateAdapter(RestClient.builder(), new ExchangeRateSettings(
            frankfurter.baseUrl(), Duration.ofSeconds(5), readTimeout));
    }

    @Test
    void readsTheRateFromTheProvider() {
        frankfurter.stubFor(get("/v2/rate/USD/GTQ").willReturn(okJson("""
            {"date": "2026-12-18", "base": "USD", "quote": "GTQ", "rate": 7.6421}
            """)));

        ExchangeRate rate = adapter().currentRate(Currency.USD, Currency.GTQ);

        assertThat(rate.rate()).isEqualByComparingTo("7.6421");
        assertThat(rate.date()).isEqualTo(LocalDate.of(2026, 12, 18));
        assertThat(rate.from()).isEqualTo(Currency.USD);
        assertThat(rate.to()).isEqualTo(Currency.GTQ);
    }

    @Test
    void aSlowProviderIsUnavailable() {
        frankfurter.stubFor(get("/v2/rate/USD/GTQ").willReturn(okJson("""
            {"date": "2026-12-18", "base": "USD", "quote": "GTQ", "rate": 7.6421}
            """).withFixedDelay(2_000)));   // más que el tiempo de lectura (500 ms)

        long start = System.nanoTime();
        assertThatThrownBy(() -> adapter(Duration.ofMillis(500)).currentRate(Currency.USD, Currency.GTQ))
            .isInstanceOf(ExchangeRateUnavailableException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(1_500));
    }

    @Test
    void aServerErrorIsUnavailable() {
        frankfurter.stubFor(get("/v2/rate/USD/GTQ").willReturn(serverError()));

        assertThatThrownBy(() -> adapter().currentRate(Currency.USD, Currency.GTQ))
            .isInstanceOf(ExchangeRateUnavailableException.class);
    }

    @Test
    void aBodyWithoutRateIsUnavailable() {
        frankfurter.stubFor(get("/v2/rate/USD/GTQ").willReturn(okJson("{}")));

        assertThatThrownBy(() -> adapter().currentRate(Currency.USD, Currency.GTQ))
            .isInstanceOf(ExchangeRateUnavailableException.class);
    }
}
