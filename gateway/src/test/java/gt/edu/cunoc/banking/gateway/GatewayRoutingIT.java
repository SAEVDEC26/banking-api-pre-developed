package gt.edu.cunoc.banking.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// Sin Eureka: la lista de instancias de banking-api es fija y apunta a un servidor HTTP mínimo que
// responde 401 y anota lo que recibe. Así se prueba solo el enrutamiento.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"eureka.client.enabled=false", "banking.security.jwt.secret=" + TestJwt.SECRET})
class GatewayRoutingIT {
    private record Received(String path, String authorization, String traceId) {
    }

    private static final List<Received> RECEIVED = new CopyOnWriteArrayList<>();
    private static final HttpServer API = startApi();

    @Value("${local.server.port}")
    int port;

    @DynamicPropertySource
    static void instances(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.banking-api[0].uri",
            () -> "http://127.0.0.1:" + API.getAddress().getPort());
    }

    @BeforeEach
    void clear() {
        RECEIVED.clear();
    }

    @AfterAll
    static void stop() {
        API.stop(0);
    }

    @Test
    void routesApiByLogicalNameWithTokenAndTraceId() throws Exception {
        String token = TestJwt.bearer("banking-api", 60);

        HttpResponse<String> response = get("/api/v1/audit-events?page=0", token);

        assertThat(RECEIVED).hasSize(1);
        assertThat(RECEIVED.getFirst().path()).isEqualTo("/api/v1/audit-events?page=0");
        assertThat(RECEIVED.getFirst().authorization()).isEqualTo(token);
        // El cliente y el servicio ven el mismo traceId, y la cabecera no se repite.
        assertThat(response.headers().allValues("X-Trace-Id")).containsExactly(RECEIVED.getFirst().traceId());
        // El 401 y su cuerpo son los del servicio: el Gateway no los cambia.
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).isEqualTo("{\"title\":\"respuesta de la API\"}");
    }

    @Test
    void anInvalidTokenNeverReachesTheService() throws Exception {
        for (String invalid : List.of("Bearer no-es-un-token", TestJwt.bearer("banking-api", -600),
                TestJwt.bearer("otro-emisor", 60))) {
            HttpResponse<String> response = get("/api/v1/audit-events", invalid);
            assertThat(response.statusCode()).isEqualTo(401);
            assertThat(response.body()).contains("Se requiere un token válido", "traceId");
        }
        assertThat(RECEIVED).isEmpty();
    }

    @Test
    void publicRoutesDoNotNeedAToken() throws Exception {
        get("/api/v1/status", null);

        assertThat(RECEIVED).extracting(Received::path).containsExactly("/api/v1/status");
    }

    @Test
    void keepsServerErrorsFromTheApi() throws Exception {
        HttpResponse<String> response = get("/api/v1/falla", TestJwt.bearer("banking-api", 60));

        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(response.body()).isEqualTo("{\"title\":\"respuesta de la API\"}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/internal/v1/customers/1", "/v3/api-docs", "/swagger-ui.html", "/actuator/env"})
    void doesNotPublishOtherPaths(String path) throws Exception {
        assertThat(get(path, TestJwt.bearer("banking-api", 60)).statusCode()).isEqualTo(404);
        assertThat(RECEIVED).isEmpty();
    }

    private HttpResponse<String> get(String path, String authorization) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpServer startApi() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
            server.createContext("/", exchange -> {
                RECEIVED.add(new Received(exchange.getRequestURI().toString(),
                    exchange.getRequestHeaders().getFirst("Authorization"),
                    exchange.getRequestHeaders().getFirst("X-Trace-Id")));
                byte[] body = "{\"title\":\"respuesta de la API\"}".getBytes();
                exchange.getResponseHeaders().add("Content-Type", "application/problem+json");
                exchange.getResponseHeaders().add("X-Trace-Id", "el-del-servicio");
                int status = exchange.getRequestURI().getPath().endsWith("/falla") ? 500 : 401;
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
