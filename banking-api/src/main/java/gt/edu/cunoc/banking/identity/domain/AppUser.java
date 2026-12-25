package gt.edu.cunoc.banking.identity.domain;

// Usuario que puede iniciar sesión. customerId solo existe para el rol CUSTOMER
// (referencia por id al módulo customers, sin llave foránea: ADR-0008).
public record AppUser(Long id, String username, String passwordHash, Role role, Long customerId) {
}
