package gt.edu.cunoc.banking.shared.errors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.util.Map;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

// Qué queda en el log por cada error: los esperados, una línea WARN; los inesperados, ERROR con la traza.
class GlobalExceptionHandlerTest {

    private static final String PRIVATE = "lucia@example.com";

    private final Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FailingController())
        .setControllerAdvice(new GlobalExceptionHandler()).build();

    @BeforeEach
    void capture() {
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void release() {
        logger.detachAppender(logs);
    }

    @ParameterizedTest
    @CsvSource({
        "/fail/invalid,      400, Invalid",
        "/fail/token,        401, BadCredentialsException",
        "/fail/credentials,  401, WrongCredentials",
        "/fail/denied,       403, AccessDeniedException",
        "/fail/missing,      404, Missing",
        "/fail/conflict,     409, Repeated",
        "/fail/rule,         422, BrokenRule",
        "/numbers/abc,       400, MethodArgumentTypeMismatchException",
        "/header,            400, MissingRequestHeaderException"})
    void anExpectedErrorIsOneWarningWithoutStackTraceNorMessage(String path, int code, String type) throws Exception {
        mvc.perform(get(path)).andExpect(status().is(code));

        assertThat(logs.list).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.WARN);
            assertThat(line.getFormattedMessage()).isEqualTo("GET " + path + " -> " + code + ": " + type);
            assertThat(line.getThrowableProxy()).isNull();
        });
    }

    @Test
    void anUnexpectedErrorKeepsItsStackTrace() throws Exception {
        mvc.perform(get("/fail/bug")).andExpect(status().isInternalServerError());

        assertThat(logs.list).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.ERROR);
            assertThat(line.getFormattedMessage()).isEqualTo("GET /fail/bug -> 500: IllegalStateException");
            assertThat(line.getThrowableProxy()).isNotNull();
        });
    }

    // Nadie la tradujo antes: es un caso sin manejar, y la traza dice cuál.
    @Test
    void anUntranslatedConstraintKeepsItsStackTrace() throws Exception {
        mvc.perform(get("/fail/constraint")).andExpect(status().isConflict());

        assertThat(logs.list).singleElement().satisfies(line -> {
            assertThat(line.getLevel()).isEqualTo(Level.WARN);
            assertThat(line.getThrowableProxy()).isNotNull();
        });
    }

    // El adaptador que llamó al servicio externo ya registró la causa.
    @Test
    void anUnavailableServiceIsNotLoggedTwice() throws Exception {
        mvc.perform(get("/fail/external")).andExpect(status().isServiceUnavailable());

        assertThat(logs.list).isEmpty();
    }

    private static class Invalid extends InvalidInputException {
        Invalid() {
            super(PRIVATE);
        }
    }

    private static class WrongCredentials extends UnauthorizedException {
        WrongCredentials() {
            super(PRIVATE);
        }
    }

    private static class Missing extends NotFoundException {
        Missing() {
            super(PRIVATE);
        }
    }

    private static class Repeated extends ConflictException {
        Repeated() {
            super(PRIVATE);
        }
    }

    private static class BrokenRule extends BusinessRuleException {
        BrokenRule() {
            super(PRIVATE);
        }
    }

    private static class ServiceDown extends ExternalServiceUnavailableException {
        ServiceDown() {
            super(PRIVATE);
        }
    }

    @RestController
    static class FailingController {

        private static final Map<String, Supplier<RuntimeException>> FAILURES = Map.of(
            "invalid", () -> new Invalid(),
            "token", () -> new BadCredentialsException(PRIVATE),
            "credentials", () -> new WrongCredentials(),
            "denied", () -> new AccessDeniedException(PRIVATE),
            "missing", () -> new Missing(),
            "conflict", () -> new Repeated(),
            "rule", () -> new BrokenRule(),
            "bug", () -> new IllegalStateException(PRIVATE),
            "constraint", () -> new DataIntegrityViolationException(PRIVATE),
            "external", () -> new ServiceDown());

        @GetMapping("/fail/{kind}")
        void fail(@PathVariable("kind") String kind) {
            throw FAILURES.get(kind).get();
        }

        @GetMapping("/numbers/{number}")
        void number(@PathVariable("number") Long number) {
        }

        @GetMapping("/header")
        void header(@RequestHeader("Idempotency-Key") String key) {
        }
    }
}
