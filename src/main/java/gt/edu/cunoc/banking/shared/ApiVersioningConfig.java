package gt.edu.cunoc.banking.shared;

import java.util.regex.Pattern;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.RequestPath;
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

    private static final Pattern VERSIONED_PATH = Pattern.compile("^/api/v\\d+(/.*)?$");

    @Override
    public void configureApiVersioning(ApiVersionConfigurer configurer) {
        configurer
            .usePathSegment(1, ApiVersioningConfig::isVersionedPath)
            .addSupportedVersions(VERSION_1)
            .setVersionRequired(false);   // las rutas sin versión (actuator, docs) no deben fallar con 400
    }

    static boolean isVersionedPath(RequestPath requestPath) {
        return VERSIONED_PATH.matcher(requestPath.pathWithinApplication().value()).matches();
    }
}
