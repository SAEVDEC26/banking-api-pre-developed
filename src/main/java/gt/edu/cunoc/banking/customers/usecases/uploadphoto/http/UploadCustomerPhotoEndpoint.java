package gt.edu.cunoc.banking.customers.usecases.uploadphoto.http;

import gt.edu.cunoc.banking.customers.usecases.uploadphoto.core.UploadCustomerPhotoCommand;
import gt.edu.cunoc.banking.customers.usecases.uploadphoto.core.UploadCustomerPhotoResult;
import gt.edu.cunoc.banking.customers.usecases.uploadphoto.core.UploadCustomerPhotoUseCase;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
class UploadCustomerPhotoEndpoint {
    private final UploadCustomerPhotoUseCase useCase;

    UploadCustomerPhotoEndpoint(UploadCustomerPhotoUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v{version}/customers/{id}/photo", version = "1", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadCustomerPhotoResponse upload(@PathVariable("id") Long id,
                                              @RequestParam("file") MultipartFile file) {
        return UploadCustomerPhotoWebMapper.toResponse(
            useCase.execute(UploadCustomerPhotoWebMapper.toCommand(id, file)));
    }

    private record UploadCustomerPhotoResponse(Long id, String name, String email, String photoReference) {
    }

    // El MultipartFile termina aquí: al Command pasan el tipo y los bytes.
    private static final class UploadCustomerPhotoWebMapper {
        private UploadCustomerPhotoWebMapper() { }

        static UploadCustomerPhotoCommand toCommand(Long customerId, MultipartFile file) {
            try {
                return new UploadCustomerPhotoCommand(customerId, file.getContentType(), file.getBytes());
            } catch (IOException ex) {
                throw new UncheckedIOException("No se pudo leer el archivo recibido", ex);
            }
        }

        static UploadCustomerPhotoResponse toResponse(UploadCustomerPhotoResult result) {
            return new UploadCustomerPhotoResponse(result.id(), result.name(),
                result.email(), result.photoReference());
        }
    }
}
