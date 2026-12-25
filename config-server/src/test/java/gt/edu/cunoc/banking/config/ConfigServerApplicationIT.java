package gt.edu.cunoc.banking.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerApplicationIT {

    @Value("${local.server.port}")
    int port;

    @Test
    void servesTheSharedAndTheServiceConfiguration() throws Exception {
        HttpResponse<String> config = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/accounts-service/default")).build(),
            HttpResponse.BodyHandlers.ofString());

        assertThat(config.statusCode()).isEqualTo(200);
        assertThat(config.body()).contains("banking.withdrawals.daily-limit.GTQ",
            "eureka.client.registry-fetch-interval-seconds");
    }
}
