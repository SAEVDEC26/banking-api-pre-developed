package gt.edu.cunoc.banking.gateway;

import jakarta.servlet.http.HttpServletRequest;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

// Solo los fallos del propio Gateway, con el mismo formato que los servicios (Problem Details).
// Una respuesta de error de un servicio (403, 404, 500...) pasa sin cambios.
@RestControllerAdvice
class GatewayErrorHandler {
    private static final Logger log = LoggerFactory.getLogger(GatewayErrorHandler.class);

    // Falta el token, venció o la firma no coincide: la petición no llega a ningún servicio.
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> unauthenticated(AuthenticationException failure, HttpServletRequest request) {
        log.warn("{} {} -> 401: {}", request.getMethod(), request.getRequestURI(),
            failure.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
            .body(problem(HttpStatus.UNAUTHORIZED, "Se requiere un token válido", request));
    }

    // El balanceador no encontró ninguna instancia registrada con ese nombre.
    @ExceptionHandler(HttpServerErrorException.class)
    ProblemDetail noInstances(HttpServerErrorException failure, HttpServletRequest request) {
        log.warn("Sin instancias: {}", failure.getMessage());
        return unavailable(request);
    }

    // Había una instancia en la lista, pero no aceptó la conexión o no respondió a tiempo.
    @ExceptionHandler(ResourceAccessException.class)
    ProblemDetail instanceUnreachable(ResourceAccessException failure, HttpServletRequest request) {
        log.warn("La instancia no respondió: {}", failure.getMessage());
        if (failure.getCause() instanceof SocketTimeoutException
                || failure.getCause() instanceof HttpTimeoutException) {
            return problem(HttpStatus.GATEWAY_TIMEOUT, "El servicio no respondió a tiempo", request);
        }
        return unavailable(request);
    }

    private static ProblemDetail unavailable(HttpServletRequest request) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "El servicio no está disponible; intente más tarde", request);
    }

    private static ProblemDetail problem(HttpStatus status, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("traceId", MDC.get(RequestTracingFilter.MDC_KEY));
        return problem;
    }
}
