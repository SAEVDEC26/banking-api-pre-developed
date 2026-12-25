package gt.edu.cunoc.banking.customers.usecases.getphoto.core;

import gt.edu.cunoc.banking.customers.core.moduleapi.CustomerNotFoundException;
import gt.edu.cunoc.banking.customers.core.port.out.ICustomerRepository;
import gt.edu.cunoc.banking.customers.core.port.out.IPhotoStorage;
import gt.edu.cunoc.banking.customers.domain.Customer;
import org.springframework.stereotype.Service;

// Caso de uso "descargar fotografía": la foto es privada; quién puede verla lo decide SecurityConfig
// (cajero o dueño del cliente). El archivo no tiene URL pública: siempre pasa por la API.
@Service
public class GetCustomerPhotoUseCase {

    private final ICustomerRepository customers;
    private final IPhotoStorage photoStorage;

    public GetCustomerPhotoUseCase(ICustomerRepository customers, IPhotoStorage photoStorage) {
        this.customers = customers;
        this.photoStorage = photoStorage;
    }

    public GetCustomerPhotoResult execute(GetCustomerPhotoQuery query) {
        Customer customer = customers.findById(query.customerId())
            .orElseThrow(() -> new CustomerNotFoundException("Cliente no encontrado"));
        if (customer.getPhotoReference() == null) {
            throw new CustomerPhotoNotFoundException();
        }
        return photoStorage.load(customer.getPhotoReference())
            .map(photo -> new GetCustomerPhotoResult(photo.contentType(), photo.content()))
            .orElseThrow(CustomerPhotoNotFoundException::new);
    }
}
