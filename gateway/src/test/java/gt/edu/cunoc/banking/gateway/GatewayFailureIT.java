package gt.edu.cunoc.banking.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// Qué recibe el cliente cuando el Gateway no obtiene respuesta de la API: 503 o 504, nunca un 500.
class GatewayFailureIT {

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false", "banking.security.jwt.secret=" + TestJwt.SECRET, "banking.security.jwt.secret=" + TestJwt.SECRET})
    class NoInstances {
        @Value("${local.server.port}")
        int port;

        @Test
        void answers503() throws Exception {
            assertProblem(get(port), 503);
        }
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false", "banking.security.jwt.secret=" + TestJwt.SECRET,
            // Eureka todavía la lista, pero nadie escucha en ese puerto.
            "spring.cloud.discovery.client.simple.instances.banking-api[0].uri=http://127.0.0.1:9"})
    class InstanceDown {
        @Value("${local.server.port}")
        int port;

        @Test
        void answers503() throws Exception {
            assertProblem(get(port), 503);
        }
    }

    @Nested
    @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false", "banking.security.jwt.secret=" + TestJwt.SECRET, "spring.http.clients.read-timeout=300ms"})
    class InstanceTooSlow {
        // Acepta la conexión y nunca responde.
        private static final ServerSocket SILENT = openSilentServer();

        @Value("${local.server.port}")
        int port;

        @DynamicPropertySource
        static void instances(DynamicPropertyRegistry registry) {
            registry.add("spring.cloud.discovery.client.simple.instances.banking-api[0].uri",
                () -> "http://127.0.0.1:" + SILENT.getLocalPort());
        }

        @Test
        void answers504() throws Exception {
            assertProblem(get(port), 504);
        }
    }

    private static ServerSocket openSilentServer() {
        try {
            return new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static HttpResponse<String> get(int port) throws Exception {
        return HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/status")).build(),
            HttpResponse.BodyHandlers.ofString());
    }

    private static void assertProblem(HttpResponse<String> response, int status) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        // El detalle no revela direcciones internas.
        assertThat(response.body()).contains("\"status\":" + status).doesNotContain("127.0.0.1", "banking-api");
    }
}
