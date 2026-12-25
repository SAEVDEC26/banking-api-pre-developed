package gt.edu.cunoc.banking.customers.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import gt.edu.cunoc.banking.RustFsTestConfiguration;
import gt.edu.cunoc.banking.customers.core.exception.PhotoStorageUnavailableException;
import gt.edu.cunoc.banking.customers.core.port.out.StoredPhoto;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;

// Adaptador contra un servidor S3 real (RustFS en Docker), sin contexto de Spring.
class S3PhotoStorageIT {

    private static final GenericContainer<?> rustfs = RustFsTestConfiguration.container("adapter-key", "adapter-secret");

    @BeforeAll
    static void start() {
        rustfs.start();
    }

    @AfterAll
    static void stop() {
        rustfs.stop();
    }

    private static S3PhotoStorage storage(String secretKey) {
        return new S3PhotoStorage(new S3StorageSettings(RustFsTestConfiguration.endpoint(rustfs), "us-east-1",
            "adapter-key", secretKey, "photos-adapter-test"));
    }

    @Test
    void storesAndLoadsAPhotoCreatingTheBucketOnFirstUse() {
        byte[] content = "imagen de prueba".getBytes(StandardCharsets.UTF_8);
        S3PhotoStorage storage = storage("adapter-secret");

        String reference = storage.store(7L, "image/png", content);

        assertThat(reference).startsWith("customers/7/");
        StoredPhoto photo = storage.load(reference).orElseThrow();
        assertThat(photo.contentType()).isEqualTo("image/png");
        assertThat(photo.content()).isEqualTo(content);
    }

    @Test
    void anUnknownReferenceIsEmpty() {
        S3PhotoStorage storage = storage("adapter-secret");
        storage.store(8L, "image/png", new byte[] {1, 2, 3});   // asegura que el bucket exista

        assertThat(storage.load("customers/8/no-existe")).isEmpty();
    }

    @Test
    void wrongCredentialsMakeTheStorageUnavailable() {
        assertThatThrownBy(() -> storage("clave-incorrecta").store(9L, "image/png", new byte[] {1}))
            .isInstanceOf(PhotoStorageUnavailableException.class);
    }
}
