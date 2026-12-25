package gt.edu.cunoc.banking.customers.infrastructure.storage;

import gt.edu.cunoc.banking.customers.core.exception.PhotoStorageUnavailableException;
import gt.edu.cunoc.banking.customers.core.port.out.IPhotoStorage;
import gt.edu.cunoc.banking.customers.core.port.out.StoredPhoto;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

// Adaptador de salida: guarda las fotografías en un bucket privado de un servidor compatible con S3.
// El mismo código sirve para AWS S3, RustFS, SeaweedFS o Garage: solo cambia el endpoint.
@Component
@EnableConfigurationProperties(S3StorageSettings.class)
class S3PhotoStorage implements IPhotoStorage {

    private static final Logger log = LoggerFactory.getLogger(S3PhotoStorage.class);

    private final S3Client s3;
    private final String bucket;
    private volatile boolean bucketReady;

    S3PhotoStorage(S3StorageSettings settings) {
        this.bucket = settings.bucket();
        this.s3 = S3Client.builder()
            .endpointOverride(URI.create(settings.endpoint()))
            .region(Region.of(settings.region()))
            .credentialsProvider(StaticCredentialsProvider.create(
                AwsBasicCredentials.create(settings.accessKey(), settings.secretKey())))
            .forcePathStyle(true)   // http://host:9000/bucket/clave, sin subdominios por bucket
            // Los servidores compatibles no siempre aceptan las sumas de verificación nuevas del SDK.
            .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
            .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
            .httpClientBuilder(UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(2))
                .socketTimeout(Duration.ofSeconds(5)))
            .build();
    }

    @Override
    public String store(Long customerId, String contentType, byte[] content) {
        String key = "customers/" + customerId + "/" + UUID.randomUUID();
        try {
            ensureBucket();
            s3.putObject(put -> put.bucket(bucket).key(key).contentType(contentType),
                RequestBody.fromBytes(content));
            log.info("Fotografía del cliente {} guardada en {}/{} ({} bytes)", customerId, bucket, key,
                content.length);
            return key;
        } catch (SdkException ex) {
            log.warn("No se pudo guardar la fotografía del cliente {}: {}", customerId, ex.getMessage());
            throw new PhotoStorageUnavailableException();
        }
    }

    @Override
    public Optional<StoredPhoto> load(String reference) {
        try {
            ResponseBytes<GetObjectResponse> object = s3.getObjectAsBytes(get -> get.bucket(bucket).key(reference));
            return Optional.of(new StoredPhoto(object.response().contentType(), object.asByteArray()));
        } catch (NoSuchKeyException ex) {
            return Optional.empty();
        } catch (SdkException ex) {
            log.warn("No se pudo leer la fotografía {}: {}", reference, ex.getMessage());
            throw new PhotoStorageUnavailableException();
        }
    }

    // El bucket se crea la primera vez que se necesita, no al arrancar: la API puede iniciar aunque el
    // almacenamiento todavía no esté listo (como el correo, no decide si la API está sana).
    private void ensureBucket() {
        if (bucketReady) {
            return;
        }
        try {
            s3.headBucket(head -> head.bucket(bucket));
        } catch (S3Exception ex) {
            if (ex.statusCode() != 404) {
                throw ex;
            }
            s3.createBucket(create -> create.bucket(bucket));   // privado: sin política pública
            log.info("Bucket {} creado", bucket);
        }
        bucketReady = true;
    }
}
