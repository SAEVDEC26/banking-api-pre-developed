package gt.edu.cunoc.banking.identity.usecases.register.core;

public record RegisterUserCommand(String username, String password, String name, String email) {

    // Sin la contraseña en toString: un log accidental no la expone.
    @Override
    public String toString() {
        return "RegisterUserCommand[username=" + username + "]";
    }
}
