package gt.edu.cunoc.banking.customers.infrastructure.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

// banking.storage.s3.*: servidor compatible con S3 (RustFS en desarrollo). Las claves llegan por
// variables de entorno (S3_ACCESS_KEY, S3_SECRET_KEY), nunca de Git.
@ConfigurationProperties("banking.storage.s3")
record S3StorageSettings(String endpoint, String region, String accessKey, String secretKey, String bucket) {
}
