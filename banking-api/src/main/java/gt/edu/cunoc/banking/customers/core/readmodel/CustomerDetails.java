package gt.edu.cunoc.banking.customers.core.readmodel;

// Modelo de lectura: datos listos para consultar, sin reconstruir el dominio.
public record CustomerDetails(Long id, String name, String email, String photoReference) {
}
