package gt.edu.cunoc.banking.customers.core.moduleapi;

// Lo que customers publica de un cliente: sin la referencia a la foto ni detalles internos.
public record CustomerSummary(Long id, String name, String email) {
}
