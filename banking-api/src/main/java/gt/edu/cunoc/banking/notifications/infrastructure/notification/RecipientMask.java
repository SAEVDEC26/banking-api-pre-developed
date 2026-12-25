package gt.edu.cunoc.banking.notifications.infrastructure.notification;

// El correo completo es un dato personal: en los logs solo va enmascarado.
final class RecipientMask {

    private RecipientMask() { }

    // ana.lopez@example.com -> a***@example.com
    static String mask(String email) {
        int at = email == null ? -1 : email.indexOf('@');
        return at <= 0 ? "***" : email.charAt(0) + "***" + email.substring(at);
    }
}
