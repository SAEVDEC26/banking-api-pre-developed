package gt.edu.cunoc.banking.customers.usecases.create.http;

import gt.edu.cunoc.banking.customers.usecases.create.core.CreateCustomerCommand;
import gt.edu.cunoc.banking.customers.usecases.create.core.CreateCustomerResult;
import gt.edu.cunoc.banking.customers.usecases.create.core.CreateCustomerUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso.
@RestController
class CreateCustomerEndpoint {
    private final CreateCustomerUseCase useCase;

    CreateCustomerEndpoint(CreateCustomerUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v{version}/customers", version = "1")
    public ResponseEntity<CreateCustomerResponse> create(
            @Valid @RequestBody CreateCustomerRequest request) {
        CreateCustomerResult result = useCase.execute(CreateCustomerWebMapper.toCommand(request));
        return ResponseEntity.created(URI.create("/api/v1/customers/" + result.id()))
            .body(CreateCustomerWebMapper.toResponse(result));
    }

    private record CreateCustomerRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
        String name,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 254, message = "El correo admite como máximo 254 caracteres")
        String email
    ) {
    }

    private record CreateCustomerResponse(Long id, String name, String email, String photoReference) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso.
    private static final class CreateCustomerWebMapper {
        private CreateCustomerWebMapper() { }

        static CreateCustomerCommand toCommand(CreateCustomerRequest request) {
            return new CreateCustomerCommand(request.name(), request.email());
        }

        static CreateCustomerResponse toResponse(CreateCustomerResult result) {
            return new CreateCustomerResponse(result.id(), result.name(),
                result.email(), result.photoReference());
        }
    }
}
