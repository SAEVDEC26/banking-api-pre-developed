package gt.edu.cunoc.banking.shared;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.server.RequestPath;

class ApiVersioningConfigTest {

    @Test
    void businessPathsUnderApiCarryAVersion() {
        assertThat(ApiVersioningConfig.isVersionedPath(RequestPath.parse("/api/v1/customers", null))).isTrue();
        assertThat(ApiVersioningConfig.isVersionedPath(RequestPath.parse("/api/v1/accounts/7/statement", null))).isTrue();
        assertThat(ApiVersioningConfig.isVersionedPath(RequestPath.parse("/api/v2/customers", null))).isTrue();
    }

    @Test
    void operationalAndDocumentationPathsAreNotVersioned() {
        for (String path : new String[] {
            "/actuator/health", "/v3/api-docs", "/swagger-ui/index.html", "/api/customers", "/api/version"
        }) {
            assertThat(ApiVersioningConfig.isVersionedPath(RequestPath.parse(path, null)))
                .as("%s no lleva versión", path)
                .isFalse();
        }
    }
}
