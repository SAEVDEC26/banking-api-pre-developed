package gt.edu.cunoc.banking.customers.infrastructure.http;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.status;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerEmailTakenException;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerSummary;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomersUnavailableException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// El adaptador contra un customers-service simulado con WireMock: qué envía y cómo traduce cada respuesta.
@SpringBootTest
class CustomersHttpAdapterIT {

    @RegisterExtension
    static final WireMockExtension SERVICE = WireMockExtension.newInstance()
        .options(wireMockConfig().dynamicPort()).build();

    @DynamicPropertySource
    static void baseUrl(DynamicPropertyRegistry registry) {
        registry.add("spring.http.serviceclient.customers-service.base-url", SERVICE::baseUrl);
        registry.add("spring.http.serviceclient.customers-service.read-timeout", () -> "300ms");
    }

    @Autowired
    private CustomersHttpAdapter customers;

    @Autowired
    private CircuitBreakerRegistry circuits;

    @AfterEach
    void clean() {
        MDC.clear();
        circuit().reset();
        SERVICE.resetAll();
    }

    @Test
    void sendsAServiceTokenAndTheTraceId() {
        SERVICE.stubFor(get("/internal/v1/customers/5").willReturn(okJson("""
            {"id": 5, "name": "Ada", "email": "ada@example.test"}""")));
        MDC.put("traceId", "traza-http");

        assertThat(customers.findSummaryById(5L)).map(CustomerSummary::email).contains("ada@example.test");

        SERVICE.verify(getRequestedFor(urlEqualTo("/internal/v1/customers/5"))
            .withHeader("Authorization", matching("Bearer .+\\..+\\..+"))
            .withHeader("X-Trace-Id", equalTo("traza-http")));
    }

    @Test
    void translatesEachAnswer() {
        SERVICE.stubFor(get("/internal/v1/customers/404").willReturn(notFound()));
        SERVICE.stubFor(get("/internal/v1/customers/500").willReturn(serverError()));
        SERVICE.stubFor(get("/internal/v1/customers/900").willReturn(okJson("{}").withFixedDelay(1000)));
        SERVICE.stubFor(post("/internal/v1/customers").willReturn(status(409)));

        assertThat(customers.findSummaryById(404L)).isEmpty();
        assertThatThrownBy(() -> customers.findSummaryById(500L)).isInstanceOf(CustomersUnavailableException.class);
        assertThatThrownBy(() -> customers.findSummaryById(900L)).isInstanceOf(CustomersUnavailableException.class);
        circuit().reset();   // los fallos anteriores ya lo abrieron
        assertThatThrownBy(() -> customers.register("Ada", "ada@example.test"))
            .isInstanceOf(CustomerEmailTakenException.class);
    }

    @Test
    void doesNotRetryARegistration() {
        SERVICE.stubFor(post("/internal/v1/customers").willReturn(serverError()));

        assertThatThrownBy(() -> customers.register("Ada", "ada@example.test"))
            .isInstanceOf(CustomersUnavailableException.class);

        SERVICE.verify(1, postRequestedFor(urlEqualTo("/internal/v1/customers")));
    }

    @Test
    void retriesAQueryThatFailsOnce() {
        SERVICE.stubFor(get("/internal/v1/customers/7").inScenario("reintento").whenScenarioStateIs(STARTED)
            .willReturn(serverError()).willSetStateTo("recuperado"));
        SERVICE.stubFor(get("/internal/v1/customers/7").inScenario("reintento").whenScenarioStateIs("recuperado")
            .willReturn(okJson("{\"id\": 7, \"name\": \"Ada\", \"email\": \"ada@example.test\"}")));

        customers.findSummaryById(7L);

        SERVICE.verify(2, getRequestedFor(urlEqualTo("/internal/v1/customers/7")));
    }

    @Test
    void opensTheCircuitAndClosesItWhenTheServiceRecovers() {
        SERVICE.stubFor(get("/internal/v1/customers/8").willReturn(serverError()));
        for (int i = 0; i < 2; i++) {   // 3 intentos cada una: la segunda ya encuentra el circuito abierto
            assertThatThrownBy(() -> customers.findSummaryById(8L)).isInstanceOf(CustomersUnavailableException.class);
        }
        assertThat(circuit().getState()).isEqualTo(CircuitBreaker.State.OPEN);

        SERVICE.resetRequests();
        assertThatThrownBy(() -> customers.findSummaryById(8L)).isInstanceOf(CustomersUnavailableException.class);
        SERVICE.verify(0, getRequestedFor(urlEqualTo("/internal/v1/customers/8")));   // no se llamó

        SERVICE.stubFor(get("/internal/v1/customers/8").willReturn(okJson("""
            {"id": 8, "name": "Ada", "email": "ada@example.test"}""")));
        circuit().transitionToHalfOpenState();   // en ejecución ocurre al vencer wait-duration-in-open-state
        customers.findSummaryById(8L);
        customers.findSummaryById(8L);
        assertThat(circuit().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    private CircuitBreaker circuit() {
        return circuits.circuitBreaker("customers-service");
    }
}
