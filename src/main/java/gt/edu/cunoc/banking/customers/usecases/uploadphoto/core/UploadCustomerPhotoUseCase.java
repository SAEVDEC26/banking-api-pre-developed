package gt.edu.cunoc.banking.customers.usecases.uploadphoto.core;

import gt.edu.cunoc.banking.customers.core.exception.InvalidCustomerPhotoException;
import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerRepository;
import gt.edu.cunoc.banking.customers.core.port.out.IPhotoStorage;
import gt.edu.cunoc.banking.customers.domain.Customer;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

// Caso de uso "subir fotografía": valida tipo y tamaño, guarda el archivo y registra la referencia.
@Service
public class UploadCustomerPhotoUseCase {

    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/png", "image/jpeg");

    private final ICustomerRepository customers;
    private final IPhotoStorage photoStorage;
    private final TransactionOperations transactions;

    public UploadCustomerPhotoUseCase(ICustomerRepository customers, IPhotoStorage photoStorage,
            TransactionOperations transactions) {
        this.customers = customers;
        this.photoStorage = photoStorage;
        this.transactions = transactions;
    }

    // Igual que la transferencia entre monedas: la llamada al almacenamiento (HTTP) va antes y fuera de la
    // transacción; solo el registro de la referencia es transaccional.
    public UploadCustomerPhotoResult execute(UploadCustomerPhotoCommand command) {
        if (!customers.findById(command.customerId()).isPresent()) {
            throw new CustomerNotFoundException("Cliente no encontrado");
        }
        if (command.content() == null || command.content().length == 0 || command.content().length > MAX_BYTES) {
            throw new InvalidCustomerPhotoException("Imagen vacia o superior a 2 MB");
        }
        if (command.contentType() == null || !ALLOWED_TYPES.contains(command.contentType())) {
            throw new InvalidCustomerPhotoException("Solo se aceptan PNG y JPEG");
        }
        String reference = photoStorage.store(command.customerId(), command.contentType(), command.content());
        return transactions.execute(status -> saveReference(command.customerId(), reference));
    }

    private UploadCustomerPhotoResult saveReference(Long customerId, String reference) {
        Customer customer = customers.findById(customerId)
            .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado"));
        customer.setPhotoReference(reference);
        Customer saved = customers.save(customer);
        return new UploadCustomerPhotoResult(saved.getId(), saved.getName(),
            saved.getEmail(), saved.getPhotoReference());
    }
}
