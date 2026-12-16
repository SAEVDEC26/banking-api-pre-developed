package gt.edu.cunoc.banking.customers.infrastructure.storage;

import gt.edu.cunoc.banking.customers.usecases.uploadphoto.core.IPhotoStorage;
import java.util.UUID;
import org.springframework.stereotype.Component;

// Adaptador secundario: simula el almacenamiento de objetos.
@Component
class MockPhotoStorage implements IPhotoStorage {

    @Override
    public String store(Long customerId, String contentType, long size) {
        String reference = "mock://customers/" + customerId + "/" + UUID.randomUUID();
        System.out.printf("[IMAGEN SIMULADA] cliente=%d tipo=%s bytes=%d referencia=%s%n",
            customerId, contentType, size, reference);
        return reference;
    }
}
