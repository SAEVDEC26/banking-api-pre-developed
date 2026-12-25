package gt.edu.cunoc.banking.customers.core;

import java.util.Locale;

// Normalización compartida por los casos de uso que reciben nombre y correo (registrar y editar).
public final class CustomerInputNormalizer {

    private CustomerInputNormalizer() { }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeName(String name) {
        return name.trim();
    }
}
