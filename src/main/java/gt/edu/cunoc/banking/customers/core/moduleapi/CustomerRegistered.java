package gt.edu.cunoc.banking.customers.core.moduleapi;

// Evento: un hecho del pasado que otros componentes pueden atender.
public record CustomerRegistered(Long customerId, String email) {
}
