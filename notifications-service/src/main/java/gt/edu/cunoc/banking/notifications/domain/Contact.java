package gt.edu.cunoc.banking.notifications.domain;

import java.time.Instant;

// Copia local de un cliente: lo que hace falta para escribirle. El dueño del dato es customers.
public record Contact(Long customerId, String name, String email, Instant updatedAt) {
}
