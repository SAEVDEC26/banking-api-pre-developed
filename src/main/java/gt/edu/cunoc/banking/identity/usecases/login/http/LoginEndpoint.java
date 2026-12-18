package gt.edu.cunoc.banking.identity.usecases.login.http;

import gt.edu.cunoc.banking.identity.usecases.login.core.LoginCommand;
import gt.edu.cunoc.banking.identity.usecases.login.core.LoginResult;
import gt.edu.cunoc.banking.identity.usecases.login.core.LoginUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.time.Instant;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// Única ruta pública de escritura: SecurityConfig la deja pasar sin token.
@RestController
class LoginEndpoint {

    private final LoginUseCase useCase;

    LoginEndpoint(LoginUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping(path = "/api/v{version}/auth/login", version = "1")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return LoginWebMapper.toResponse(useCase.execute(LoginWebMapper.toCommand(request)));
    }

    private record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio") String username,
        @NotBlank(message = "La contraseña es obligatoria") String password
    ) {
        // Sin la contraseña en toString: un log accidental no la expone.
        @Override
        public String toString() {
            return "LoginRequest[username=" + username + "]";
        }
    }

    private record LoginResponse(String accessToken, String tokenType, long expiresIn) {
    }

    private static final class LoginWebMapper {

        private LoginWebMapper() { }

        static LoginCommand toCommand(LoginRequest request) {
            return new LoginCommand(request.username(), request.password());
        }

        static LoginResponse toResponse(LoginResult result) {
            long seconds = Duration.between(Instant.now(), result.expiresAt()).toSeconds();
            return new LoginResponse(result.accessToken(), "Bearer", Math.max(seconds, 0));
        }
    }
}
