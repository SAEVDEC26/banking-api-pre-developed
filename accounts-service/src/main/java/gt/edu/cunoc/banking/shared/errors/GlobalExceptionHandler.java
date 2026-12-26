package gt.edu.cunoc.banking.shared.errors;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// Único traductor de errores: tipo de excepción → código HTTP y Problem Details (RFC 9457).
// ResponseEntityExceptionHandler ya traduce los errores de Spring MVC (JSON mal formado, tipo de
// parámetro, validación de parámetros, 405, 406, 415) a ProblemDetail.
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String TYPE_BASE = "https://banking.example/problems/";

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail notFound(NotFoundException ex, HttpServletRequest request) {
        logFailure(ex, HttpStatus.NOT_FOUND, request);
        return at(request, problem(HttpStatus.NOT_FOUND, "not-found", "Recurso no encontrado", ex.getMessage()));
    }

    @ExceptionHandler(ConflictException.class)
    ProblemDetail conflict(ConflictException ex, HttpServletRequest request) {
        logFailure(ex, HttpStatus.CONFLICT, request);
        return at(request, problem(HttpStatus.CONFLICT, "conflict", "Conflicto con el estado actual", ex.getMessage()));
    }

    @ExceptionHandler(BusinessRuleException.class)
    ProblemDetail businessRule(BusinessRuleException ex, HttpServletRequest request) {
        logFailure(ex, HttpStatus.UNPROCESSABLE_CONTENT, request);
        return at(request, problem(HttpStatus.UNPROCESSABLE_CONTENT, "business-rule",
            "Regla de negocio incumplida", ex.getMessage()));
    }

    @ExceptionHandler(InvalidInputException.class)
    ProblemDetail invalidInput(InvalidInputException ex, HttpServletRequest request) {
        logFailure(ex, HttpStatus.BAD_REQUEST, request);
        return at(request, problem(HttpStatus.BAD_REQUEST, "invalid-input", "Entrada inválida", ex.getMessage()));
    }

    @ExceptionHandler(UnauthorizedException.class)
    ProblemDetail unauthorized(UnauthorizedException ex, HttpServletRequest request) {
        logFailure(ex, HttpStatus.UNAUTHORIZED, request);
        return at(request, problem(HttpStatus.UNAUTHORIZED, "unauthorized", "No autenticado", ex.getMessage()));
    }

    // Un servicio externo no respondió a tiempo o falló: 503, la operación no se hizo y se puede reintentar.
    // No se registra aquí: el adaptador que lo llamó ya dejó un WARN con la causa.
    @ExceptionHandler(ExternalServiceUnavailableException.class)
    ProblemDetail externalServiceUnavailable(ExternalServiceUnavailableException ex, HttpServletRequest request) {
        return at(request, problem(HttpStatus.SERVICE_UNAVAILABLE, "service-unavailable",
            "Servicio externo no disponible", ex.getMessage()));
    }

    // Llega desde ProblemDetailsSecurityHandler: falta el token, venció o la firma no coincide.
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> unauthenticated(AuthenticationException ex, HttpServletRequest request) {
        logFailure(ex, HttpStatus.UNAUTHORIZED, request);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
            .body(at(request, problem(HttpStatus.UNAUTHORIZED, "unauthorized", "No autenticado",
                "Se requiere un token válido")));
    }

    // Token válido, pero sin el rol o sin ser dueño del recurso (desde los filtros o desde un endpoint).
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail forbidden(AccessDeniedException ex, HttpServletRequest request) {
        logFailure(ex, HttpStatus.FORBIDDEN, request);
        return at(request, problem(HttpStatus.FORBIDDEN, "forbidden", "Acceso denegado",
            "No tiene permiso para realizar esta operación"));
    }

    // Una restricción de la base que no se tradujo antes: 409 sin el mensaje SQL.
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail dataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Violación de integridad de datos", ex);
        return at(request, problem(HttpStatus.CONFLICT, "conflict", "Conflicto con el estado actual",
            "Los datos enviados chocan con datos ya registrados"));
    }

    // Cualquier otro error: 500 genérico; la traza queda solo en el log del servidor.
    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception ex, HttpServletRequest request) {
        logFailure(ex, HttpStatus.INTERNAL_SERVER_ERROR, request);
        return at(request, problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", "Error interno",
            "Ocurrió un error inesperado"));
    }

    // Validación de forma del Request (@Valid): 400 con la extensión errors (campo y mensaje).
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation", "Datos de entrada inválidos",
            "La petición tiene campos inválidos");
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> Map.of("field", error.getField(), "message", messageOf(error.getDefaultMessage())))
            .toList();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    // Validación de parámetros del método (por ejemplo, @Positive en el {id} de la ruta).
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation", "Datos de entrada inválidos",
            "La petición tiene parámetros inválidos");
        List<Map<String, String>> errors = ex.getParameterValidationResults().stream()
            .flatMap(result -> result.getResolvableErrors().stream()
                .map(error -> Map.of("field", error instanceof FieldError field
                        ? field.getField() : result.getMethodParameter().getParameterName(),
                    "message", messageOf(error.getDefaultMessage()))))
            .toList();
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, HttpStatus.BAD_REQUEST, request);
    }

    // Falta un dato obligatorio fuera del cuerpo, por ejemplo la cabecera Idempotency-Key.
    @Override
    protected ResponseEntity<Object> handleServletRequestBindingException(
            ServletRequestBindingException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detail = ex instanceof MissingRequestHeaderException missing
            ? "Falta la cabecera " + missing.getHeaderName() : "Falta un dato obligatorio de la petición";
        return handleExceptionInternal(ex, problem(HttpStatus.BAD_REQUEST, "missing-value",
            "Dato obligatorio ausente", detail), headers, status, request);
    }

    // Tipo de parámetro incorrecto (por ejemplo, /api/customers/abc): sin el mensaje de conversión.
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "invalid-parameter", "Parámetro inválido",
            "El parámetro '" + ex.getPropertyName() + "' no tiene un valor válido");
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    // Cuerpo ilegible: JSON mal formado o un valor de enumeración desconocido.
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "malformed-body", "Cuerpo de la petición inválido",
            "El cuerpo no es un JSON válido o contiene valores no permitidos");
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    // Los errores que traduce Spring MVC pasan por aquí: se registran con la misma regla.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (request instanceof ServletWebRequest servlet) {
            logFailure(ex, statusCode, servlet.getRequest());
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    // Spring no completa instance: se asignan la ruta y el traceId a todo ProblemDetail.
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem && request instanceof ServletWebRequest servlet) {
            at(servlet.getRequest(), problem);
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    // Error esperado (4xx): una línea WARN con el tipo; ni traza ni mensaje, que puede llevar datos personales.
    // Error inesperado (5xx): ERROR con la traza, para encontrar la causa.
    private static void logFailure(Exception ex, HttpStatusCode status, HttpServletRequest request) {
        if (status.is5xxServerError()) {
            log.error("{} {} -> {}: {}", request.getMethod(), request.getRequestURI(), status.value(),
                ex.getClass().getSimpleName(), ex);
            return;
        }
        log.warn("{} {} -> {}: {}", request.getMethod(), request.getRequestURI(), status.value(),
            ex.getClass().getSimpleName());
    }

    // Ruta de la petición y traceId (lo pone RequestTracingFilter en el MDC): quien recibe el error
    // puede reportarlo y el equipo encuentra las líneas de log de esa petición.
    private static ProblemDetail at(HttpServletRequest request, ProblemDetail problem) {
        if (problem.getInstance() == null) {
            problem.setInstance(URI.create(request.getRequestURI()));
        }
        String traceId = MDC.get("traceId");
        if (traceId != null) {
            problem.setProperty("traceId", traceId);
        }
        return problem;
    }

    private static ProblemDetail problem(HttpStatus status, String type, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_BASE + type));
        problem.setTitle(title);
        return problem;
    }

    private static String messageOf(String message) {
        return message == null ? "Valor inválido" : message;
    }
}
