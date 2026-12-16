package gt.edu.cunoc.banking.customers.core.event;

// Evento: un hecho del pasado que otros componentes pueden atender.
public record CustomerRegistered(Long customerId, String email) {
}
