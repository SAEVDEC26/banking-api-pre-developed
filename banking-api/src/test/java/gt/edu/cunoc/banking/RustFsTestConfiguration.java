package gt.edu.cunoc.banking;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

// RustFS desechable (compatible con S3) para las pruebas que guardan fotografías: misma imagen que compose.yaml.
// No hay @ServiceConnection para S3: el endpoint se entrega a Spring con un DynamicPropertyRegistrar.
@TestConfiguration(proxyBeanMethods = false)
public class RustFsTestConfiguration {

    public static final String IMAGE = "rustfs/rustfs:1.0.7";

    @Bean
    GenericContainer<?> rustfs(Environment environment) {
        return container(environment.getProperty("banking.storage.s3.access-key"),
            environment.getProperty("banking.storage.s3.secret-key"));
    }

    @Bean
    DynamicPropertyRegistrar s3Endpoint(GenericContainer<?> rustfs) {
        return registry -> registry.add("banking.storage.s3.endpoint", () -> endpoint(rustfs));
    }

    public static GenericContainer<?> container(String accessKey, String secretKey) {
        return new GenericContainer<>(IMAGE)
            .withEnv("RUSTFS_ACCESS_KEY", accessKey)
            .withEnv("RUSTFS_SECRET_KEY", secretKey)
            .withExposedPorts(9000)
            .waitingFor(Wait.forHttp("/health").forPort(9000));
    }

    public static String endpoint(GenericContainer<?> rustfs) {
        return "http://" + rustfs.getHost() + ":" + rustfs.getMappedPort(9000);
    }
}
