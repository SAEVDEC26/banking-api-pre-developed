package gt.edu.cunoc.banking.identity.infrastructure.persistence;

import gt.edu.cunoc.banking.identity.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Solo lectura desde la aplicación: los usuarios los crea la migración de demostración.
@Entity
@Table(name = "app_users")
class AppUserJpaEntity {
    @Id
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role;

    @Column(name = "customer_id")
    private Long customerId;

    protected AppUserJpaEntity() { }

    Long getId() { return id; }
    String getUsername() { return username; }
    String getPasswordHash() { return passwordHash; }
    Role getRole() { return role; }
    Long getCustomerId() { return customerId; }
}
