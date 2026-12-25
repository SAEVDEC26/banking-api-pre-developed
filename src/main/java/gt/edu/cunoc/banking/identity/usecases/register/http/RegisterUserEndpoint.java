package gt.edu.cunoc.banking.identity.usecases.register.http;

import gt.edu.cunoc.banking.identity.usecases.register.core.RegisterUserCommand;
import gt.edu.cunoc.banking.identity.usecases.register.core.RegisterUserResult;
import gt.edu.cunoc.banking.identity.usecases.register.core.RegisterUserUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Ruta pública: quien se registra todavía no tiene token. Después inicia sesión con /auth/login.
@RestController
class RegisterUserEndpoint {

    private final RegisterUserUseCase useCase;

    RegisterUserEndpoint(RegisterUserUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v{version}/auth/register", version = "1")
    public ResponseEntity<RegisterUserResponse> register(@Valid @RequestBody RegisterUserRequest request) {
        RegisterUserResult result = useCase.execute(RegisterUserWebMapper.toCommand(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(RegisterUserWebMapper.toResponse(result));
    }

    private record RegisterUserRequest(
        @NotNull(message = "El usuario es obligatorio")
        @Pattern(regexp = "[a-z0-9._-]{4,50}",
            message = "El usuario admite de 4 a 50 minúsculas, dígitos, puntos o guiones")
        String username,

        @NotNull(message = "La contraseña es obligatoria")
        @Size(min = 10, message = "La contraseña debe tener al menos 10 caracteres")
        String password,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
        String name,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 254, message = "El correo admite como máximo 254 caracteres")
        String email
    ) {
        // BCrypt solo usa los primeros 72 bytes: una contraseña más larga se rechaza en lugar de recortarse.
        @AssertTrue(message = "La contraseña admite como máximo 72 bytes")
        public boolean isPasswordWithinLimit() {
            return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
        }

        @Override
        public String toString() {
            return "RegisterUserRequest[username=" + username + "]";
        }
    }

    private record RegisterUserResponse(String username, Long customerId) {
    }

    private static final class RegisterUserWebMapper {

        private RegisterUserWebMapper() { }

        static RegisterUserCommand toCommand(RegisterUserRequest request) {
            return new RegisterUserCommand(request.username(), request.password(), request.name(), request.email());
        }

        static RegisterUserResponse toResponse(RegisterUserResult result) {
            return new RegisterUserResponse(result.username(), result.customerId());
        }
    }
}
