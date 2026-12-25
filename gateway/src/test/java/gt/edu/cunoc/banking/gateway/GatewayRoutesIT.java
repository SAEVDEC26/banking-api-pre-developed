package gt.edu.cunoc.banking.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

// A qué servicio llega cada ruta. Cada servicio simulado responde con su propio nombre.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"eureka.client.enabled=false", "banking.security.jwt.secret=" + TestJwt.SECRET})
class GatewayRoutesIT {

    private static final Map<String, HttpServer> SERVICES = new TreeMap<>();

    @Value("${local.server.port}")
    int port;

    @DynamicPropertySource
    static void instances(DynamicPropertyRegistry registry) throws Exception {
        for (String name : List.of("banking-api", "accounts-service", "customers-service", "notifications-service")) {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                exchange.sendResponseHeaders(200, name.length());
                exchange.getResponseBody().write(name.getBytes());
                exchange.close();
            });
            server.start();
            SERVICES.put(name, server);
            registry.add("spring.cloud.discovery.client.simple.instances." + name + "[0].uri",
                () -> "http://127.0.0.1:" + server.getAddress().getPort());
        }
    }

    @AfterAll
    static void stop() {
        SERVICES.values().forEach(server -> server.stop(0));
    }

    @ParameterizedTest
    @CsvSource({
        "/api/v1/customers,                          customers-service",
        "/api/v1/customers/1,                        customers-service",
        "/api/v1/customers/1/photo,                  customers-service",
        "/api/v1/customers/1/accounts,               accounts-service",
        "/api/v1/customers/1/profile-with-accounts,  banking-api",
        "/api/v1/notifications,                      notifications-service",
        "/api/v1/reports/daily-activity,             banking-api",
        "/api/v1/audit-events,                       banking-api",
        "/api/v1/accounts/1/statement,               accounts-service",
        "/api/v1/interbank-transfers/7,              accounts-service",
        "/api/v1/transfers,                          accounts-service"
    })
    void sendsEachPathToItsService(String path, String service) throws Exception {
        HttpResponse<String> response = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Authorization", TestJwt.bearer("banking-api", 60)).build(),
            HttpResponse.BodyHandlers.ofString());

        assertThat(response.body()).isEqualTo(service);
    }
}
