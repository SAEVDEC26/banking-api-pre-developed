package gt.edu.cunoc.banking.identity.core.port.out;

// La contraseña nunca se guarda: solo su hash adaptativo (BCrypt en el adaptador).
public interface IPasswordHasher {

    // passwordHash es null si el usuario no existe: se compara igual y devuelve false,
    // para que la respuesta tarde lo mismo y el tiempo no revele qué usuarios existen.
    boolean matches(String rawPassword, String passwordHash);

    String hash(String rawPassword);
}
