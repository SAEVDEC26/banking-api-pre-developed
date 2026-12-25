package gt.edu.cunoc.banking.shared;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.RequestPath;
import org.springframework.web.accept.ApiVersionParser;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Versionamiento nativo de Spring Framework 7 por segmento de ruta: en /api/v1/customers la versión es
 * el segmento 1 (el 0 es "api"). Cada endpoint declara la versión que atiende con
 * {@code @GetMapping(path = "/api/v{version}/...", version = "1")}.
 * Actuator, /v3/api-docs y Swagger UI no son parte del contrato de negocio y quedan sin versión.
 */
@Configuration
public class ApiVersioningConfig implements WebMvcConfigurer {

    public static final String VERSION_1 = "1";

    // Una sola forma de escribir cada versión: v1. Si v1.0 o v01 también fueran la versión 1, evadirían las reglas
    // de seguridad, que comparan la ruta "/api/v1/...". Cualquier otra forma responde 400.
    private static final Pattern VERSION = Pattern.compile("v?([1-9]\\d*)");
    private static final ApiVersionParser<Integer> VERSION_PARSER = ApiVersioningConfig::parseVersion;

    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        configurer
            .usePathSegment(1, ApiVersioningConfig::isVersionedPath)
            .setVersionParser(VERSION_PARSER)
            .addSupportedVersions(VERSION_1)
            .setVersionRequired(false);   // las rutas sin versión (actuator, docs) no deben fallar con 400
    }

    static Integer parseVersion(String version) {
        Matcher matcher = VERSION.matcher(version);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Versión no válida: " + version);
        }
        return Integer.valueOf(matcher.group(1));
    }

    // Todo lo que atendería "/api/v{version}/...", con los segmentos ya decodificados.
    static boolean isVersionedPath(RequestPath requestPath) {
        List<String> segments = requestPath.pathWithinApplication().elements().stream()
            .filter(PathContainer.PathSegment.class::isInstance)
            .map(element -> ((PathContainer.PathSegment) element).valueToMatch())
            .toList();
        return segments.size() > 2 && segments.get(0).equals("api") && segments.get(1).startsWith("v");
    }
}
