package gt.edu.cunoc.banking.customers.usecases.getphoto.http;

import gt.edu.cunoc.banking.customers.usecases.getphoto.core.GetCustomerPhotoQuery;
import gt.edu.cunoc.banking.customers.usecases.getphoto.core.GetCustomerPhotoResult;
import gt.edu.cunoc.banking.customers.usecases.getphoto.core.GetCustomerPhotoUseCase;
import jakarta.validation.constraints.Positive;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Devuelve los bytes de la imagen con su tipo. no-store: una foto privada no debe quedar en cachés.
@RestController
class GetCustomerPhotoEndpoint {

    private final GetCustomerPhotoUseCase useCase;

    GetCustomerPhotoEndpoint(GetCustomerPhotoUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping(path = "/api/v{version}/customers/{id}/photo", version = "1")
    public ResponseEntity<byte[]> photo(
            @PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id) {
        GetCustomerPhotoResult result = useCase.execute(new GetCustomerPhotoQuery(id));
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(result.contentType()))
            .cacheControl(CacheControl.noStore())
            .body(result.content());
    }
}
