package gt.edu.cunoc.banking.customers.core.readmodel;

// Criterios de búsqueda de clientes: filtro opcional, página y orden ya validados.
public record CustomerSearchFilter(String name, int page, int size, String sortProperty, boolean ascending) {
}
