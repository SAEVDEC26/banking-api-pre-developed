package gt.edu.cunoc.banking.gateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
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

// El traceId nace aquí, en la entrada del sistema: el Gateway lo agrega a la petición que reenvía y cada servicio
// lo escribe en sus logs. Va antes de la seguridad, para que un 401 también lo lleve.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RequestTracingFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Trace-Id";
    static final String MDC_KEY = "traceId";

    // Se acepta el id que envía el cliente solo si es corto y sin caracteres raros.
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");
    private static final Logger log = LoggerFactory.getLogger(RequestTracingFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long start = System.nanoTime();
        String traceId = Optional.ofNullable(request.getHeader(HEADER))
            .filter(id -> SAFE_ID.matcher(id).matches())
            .orElseGet(() -> UUID.randomUUID().toString().replace("-", ""));
        MDC.put(MDC_KEY, traceId);
        response.setHeader(HEADER, traceId);
        try {
            chain.doFilter(new RequestWithTraceId(request, traceId), new SingleTraceIdResponse(response));
        } finally {
            log.atLevel(levelOf(request, response)).log("{} {} -> {} ({} ms)", request.getMethod(),
                request.getRequestURI(), response.getStatus(), (System.nanoTime() - start) / 1_000_000);
            MDC.remove(MDC_KEY);
        }
    }

    // Docker consulta la salud cada pocos segundos: si responde bien, solo se ve en DEBUG; si falla, en INFO.
    private static Level levelOf(HttpServletRequest request, HttpServletResponse response) {
        boolean healthy = request.getRequestURI().startsWith("/actuator/health") && response.getStatus() < 400;
        return healthy ? Level.DEBUG : Level.INFO;
    }

    // La petición original no se puede modificar: se envuelve para que tenga la cabecera.
    private static final class RequestWithTraceId extends HttpServletRequestWrapper {
        private final String traceId;

        RequestWithTraceId(HttpServletRequest request, String traceId) {
            super(request);
            this.traceId = traceId;
        }

        @Override
        public String getHeader(String name) {
            return HEADER.equalsIgnoreCase(name) ? traceId : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            return HEADER.equalsIgnoreCase(name)
                ? Collections.enumeration(Set.of(traceId)) : super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>();
            Collections.list(super.getHeaderNames()).stream()
                .filter(name -> !HEADER.equalsIgnoreCase(name)).forEach(names::add);
            names.add(HEADER);
            return Collections.enumeration(names);
        }
    }

    // El servicio también responde con X-Trace-Id: sin esto, el cliente recibiría la cabecera repetida.
    private static final class SingleTraceIdResponse extends HttpServletResponseWrapper {

        SingleTraceIdResponse(HttpServletResponse response) {
            super(response);
        }

        @Override
        public void addHeader(String name, String value) {
            if (!HEADER.equalsIgnoreCase(name)) {
                super.addHeader(name, value);
            }
        }
    }
}
