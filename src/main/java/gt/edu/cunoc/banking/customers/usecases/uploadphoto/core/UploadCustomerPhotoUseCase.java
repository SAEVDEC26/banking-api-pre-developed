package gt.edu.cunoc.banking.customers.usecases.uploadphoto.core;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import gt.edu.cunoc.banking.customers.core.exception.InvalidCustomerPhotoException;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerRepository;
import gt.edu.cunoc.banking.customers.usecases.uploadphoto.core.IPhotoStorage;
import gt.edu.cunoc.banking.customers.domain.Customer;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso "subir fotografía": valida tipo y tamaño y delega el almacenamiento en el puerto.
@Service
public class UploadCustomerPhotoUseCase {
    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/png", "image/jpeg");

    private final ICustomerRepository customers;
    private final IPhotoStorage photoStorage;

    public UploadCustomerPhotoUseCase(ICustomerRepository customers, IPhotoStorage photoStorage) {
        this.customers = customers;
        this.photoStorage = photoStorage;
    }

    @Transactional
    public UploadCustomerPhotoResult execute(UploadCustomerPhotoCommand command) {
        Customer customer = customers.findById(command.customerId())
            .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado"));
        if (command.size() == 0 || command.size() > MAX_BYTES) {
            throw new InvalidCustomerPhotoException("Imagen vacia o superior a 2 MB");
        }
        if (command.contentType() == null || !ALLOWED_TYPES.contains(command.contentType())) {
            throw new InvalidCustomerPhotoException("Solo se aceptan PNG y JPEG");
        }

        String reference = photoStorage.store(customer.getId(), command.contentType(), command.size());
        customer.setPhotoReference(reference);
        Customer saved = customers.save(customer);
        return new UploadCustomerPhotoResult(saved.getId(), saved.getName(),
            saved.getEmail(), saved.getPhotoReference());
    }
}
