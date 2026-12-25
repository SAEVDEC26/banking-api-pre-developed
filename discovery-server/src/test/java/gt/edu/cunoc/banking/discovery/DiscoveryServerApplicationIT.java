package gt.edu.cunoc.banking.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DiscoveryServerApplicationIT {

    @Value("${local.server.port}")
    int port;

    @Test
    void registryStartsEmptyAndDoesNotRegisterItself() throws Exception {
        HttpResponse<String> apps = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/eureka/apps"))
                .header("Accept", "application/json").build(),
            HttpResponse.BodyHandlers.ofString());

        assertThat(apps.statusCode()).isEqualTo(200);
        assertThat(apps.body()).contains("\"application\":[]");
    }
}
