package gt.edu.cunoc.banking.payments.domain;

// Respuesta definitiva del otro banco. No contestar no es una respuesta.
public record BankAnswer(boolean accepted, String reason) {

    public static BankAnswer accept() {
        return new BankAnswer(true, null);
    }

    public static BankAnswer reject(String reason) {
        return new BankAnswer(false, reason);
    }
}
