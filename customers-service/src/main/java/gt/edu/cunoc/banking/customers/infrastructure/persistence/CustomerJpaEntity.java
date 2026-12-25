package gt.edu.cunoc.banking.customers.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "customers",
    uniqueConstraints = @UniqueConstraint(
        name = CustomerJpaEntity.EMAIL_UNIQUE_CONSTRAINT, columnNames = "email"))
class CustomerJpaEntity {
    static final String EMAIL_UNIQUE_CONSTRAINT = "uk_customers_email";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "photo_reference", length = 200)
    private String photoReference;

    protected CustomerJpaEntity() { }

    public CustomerJpaEntity(Long id, String name, String email, String photoReference) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.photoReference = photoReference;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhotoReference() { return photoReference; }
}
