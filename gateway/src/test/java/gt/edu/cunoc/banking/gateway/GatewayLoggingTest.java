package gt.edu.cunoc.banking.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;

class GatewayLoggingTest {

    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private Logger logger;

    @AfterEach
    void release() {
        logger.detachAppender(logs);
        logger.setLevel(null);
    }

    // Un healthcheck que responde bien solo se ve en DEBUG; si falla, se ve como cualquier petición.
    @ParameterizedTest
    @CsvSource({
        "/actuator/health/readiness, 200, DEBUG",
        "/actuator/health/readiness, 503, INFO",
        "/api/v1/customers,          200, INFO"})
    void logsEachRequestAtItsLevel(String path, int status, String level) throws Exception {
        capture(RequestTracingFilter.class);

        new RequestTracingFilter().doFilter(new MockHttpServletRequest("GET", path), new MockHttpServletResponse(),
            (request, response) -> ((HttpServletResponse) response).setStatus(status));

        assertThat(logs.list).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.toLevel(level));
            assertThat(line.getFormattedMessage()).startsWith("GET " + path + " -> " + status + " (");
        });
    }

    @Test
    void aRejectedTokenIsOneWarningWithoutStackTrace() {
        capture(GatewayErrorHandler.class);

        new GatewayErrorHandler().unauthenticated(new BadCredentialsException("detalle interno"),
            new MockHttpServletRequest("GET", "/api/v1/customers"));

        assertThat(logs.list).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.WARN);
            assertThat(line.getFormattedMessage())
                .isEqualTo("GET /api/v1/customers -> 401: BadCredentialsException");
            assertThat(line.getThrowableProxy()).isNull();
        });
    }

    private void capture(Class<?> source) {
        logger = (Logger) LoggerFactory.getLogger(source);
        logger.setLevel(Level.DEBUG);
        logs.start();
        logger.addAppender(logs);
    }
}
