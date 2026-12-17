package gt.edu.cunoc.banking.identity.usecases.login.core;

import gt.edu.cunoc.banking.identity.core.exception.InvalidCredentialsException;
import gt.edu.cunoc.banking.identity.core.port.out.IPasswordHasher;
import gt.edu.cunoc.banking.identity.core.port.out.ITokenIssuer;
import gt.edu.cunoc.banking.identity.core.port.out.IUserRepository;
import gt.edu.cunoc.banking.identity.core.port.out.IssuedToken;
import gt.edu.cunoc.banking.identity.domain.AppUser;
import java.util.Optional;
import org.springframework.stereotype.Service;

// Caso de uso "iniciar sesión": verifica credenciales y emite un token; no guarda sesión.
@Service
public class LoginUseCase {

    private final IUserRepository users;
    private final IPasswordHasher passwords;
    private final ITokenIssuer tokens;

    public LoginUseCase(IUserRepository users, IPasswordHasher passwords, ITokenIssuer tokens) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    public LoginResult execute(LoginCommand command) {
        Optional<AppUser> user = users.findByUsername(command.username());
        // Se compara aunque el usuario no exista: misma respuesta y mismo tiempo en los dos casos.
        boolean valid = passwords.matches(command.password(), user.map(AppUser::passwordHash).orElse(null));
        if (user.isEmpty() || !valid) {
            throw new InvalidCredentialsException();
        }
        IssuedToken token = tokens.issue(user.get());
        return new LoginResult(token.value(), token.expiresAt());
    }
}
