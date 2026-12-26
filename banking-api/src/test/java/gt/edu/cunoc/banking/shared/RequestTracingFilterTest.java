package gt.edu.cunoc.banking.shared;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestTracingFilterTest {

    private final Logger logger = (Logger) LoggerFactory.getLogger(RequestTracingFilter.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void capture() {
        logger.setLevel(Level.DEBUG);
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void release() {
        logger.detachAppender(logs);
        logger.setLevel(null);
    }

    // Un healthcheck que responde bien solo se ve en DEBUG; si falla, se ve como cualquier petición.
    @ParameterizedTest
    @CsvSource({
        "/actuator/health/readiness, 200, DEBUG",
        "/actuator/health,           200, DEBUG",
        "/actuator/health/readiness, 503, INFO",
        "/actuator/refresh,          200, INFO",
        "/api/v1/customers,          200, INFO",
        "/api/v1/customers/999,      404, INFO"})
    void logsEachRequestAtItsLevel(String path, int status, String level) throws Exception {
        new RequestTracingFilter().doFilter(new MockHttpServletRequest("GET", path), new MockHttpServletResponse(),
            (request, response) -> ((MockHttpServletResponse) response).setStatus(status));

        assertThat(logs.list).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.toLevel(level));
            assertThat(line.getFormattedMessage()).startsWith("GET " + path + " -> " + status + " (");
        });
    }
}
