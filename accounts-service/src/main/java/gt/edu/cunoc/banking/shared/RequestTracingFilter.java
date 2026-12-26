package gt.edu.cunoc.banking.shared;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.slf4j.event.Level;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Filtro de la cadena HTTP: da un traceId a cada petición (MDC y cabecera X-Trace-Id) y registra
// método, ruta, estado y duración. Va primero, antes de la cadena de seguridad, para que un 401
// también lleve traceId.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RequestTracingFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Trace-Id";
    static final String MDC_KEY = "traceId";
    // Se acepta el id que envía el cliente solo si es corto y sin caracteres raros (evita inyectar texto en los logs).
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");
    private static final Logger log = LoggerFactory.getLogger(RequestTracingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        String traceId = Optional.ofNullable(request.getHeader(HEADER))
            .filter(id -> SAFE_ID.matcher(id).matches())
            .orElseGet(() -> UUID.randomUUID().toString().replace("-", ""));
        MDC.put(MDC_KEY, traceId);       // cada línea de log de este hilo lo incluye
        response.setHeader(HEADER, traceId);
        try {
            chain.doFilter(request, response); // pasa la petición al siguiente filtro
        } finally {
            log.atLevel(levelOf(request, response)).log("{} {} -> {} ({} ms)", request.getMethod(),
                request.getRequestURI(), response.getStatus(), (System.nanoTime() - start) / 1_000_000);
            MDC.remove(MDC_KEY);         // el hilo se reutiliza: no debe heredar este id
        }
    }

    // Docker consulta la salud cada pocos segundos: si responde bien, solo se ve en DEBUG; si falla, en INFO.
    private static Level levelOf(HttpServletRequest request, HttpServletResponse response) {
        boolean healthy = request.getRequestURI().startsWith("/actuator/health") && response.getStatus() < 400;
        return healthy ? Level.DEBUG : Level.INFO;
    }
}
