package gt.edu.cunoc.banking.customers.usecases.edit.http;

import gt.edu.cunoc.banking.customers.usecases.edit.core.EditCustomerCommand;
import gt.edu.cunoc.banking.customers.usecases.edit.core.EditCustomerResult;
import gt.edu.cunoc.banking.customers.usecases.edit.core.EditCustomerUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// REPR en un solo archivo: el Request, el Response y el WebMapper son tipos internos del Endpoint.
@RestController
class EditCustomerEndpoint {

    private final EditCustomerUseCase useCase;

    EditCustomerEndpoint(EditCustomerUseCase useCase) {
        this.useCase = useCase;
    }

    @PutMapping(path = "/api/v{version}/customers/{id}", version = "1")
    public ResponseEntity<EditCustomerResponse> edit(
            @PathVariable("id") @Positive(message = "El identificador debe ser positivo") Long id,
            @Valid @RequestBody EditCustomerRequest request) {
        EditCustomerResult result = useCase.execute(EditCustomerWebMapper.toCommand(id, request));
        return ResponseEntity.ok(EditCustomerWebMapper.toResponse(result));
    }

    private record EditCustomerRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
        String name,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 254, message = "El correo admite como máximo 254 caracteres")
        String email
    ) {
    }

    private record EditCustomerResponse(Long id, String name, String email) {
    }

    private static final class EditCustomerWebMapper {

        private EditCustomerWebMapper() { }

        static EditCustomerCommand toCommand(Long id, EditCustomerRequest request) {
            return new EditCustomerCommand(id, request.name(), request.email());
        }

        static EditCustomerResponse toResponse(EditCustomerResult result) {
            return new EditCustomerResponse(result.id(), result.name(), result.email());
        }
    }
}
