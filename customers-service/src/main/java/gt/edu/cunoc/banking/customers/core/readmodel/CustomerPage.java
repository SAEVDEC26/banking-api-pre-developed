package gt.edu.cunoc.banking.customers.core.readmodel;

import java.util.List;

// Una página de clientes y los datos para navegar entre páginas.
public record CustomerPage(List<CustomerDetails> content, int page, int size,
                           long totalElements, int totalPages) {
}
