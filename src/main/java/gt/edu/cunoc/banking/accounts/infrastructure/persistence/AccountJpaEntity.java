package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.customers.infrastructure.persistence.CustomerJpaEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "accounts")
class AccountJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerJpaEntity customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private AccountType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    protected AccountJpaEntity() { }

    public AccountJpaEntity(Long id, CustomerJpaEntity customer, AccountType type, BigDecimal balance) {
        this.id = id;
        this.customer = customer;
        this.type = type;
        this.balance = balance;
    }

    public Long getId() { return id; }
    public CustomerJpaEntity getCustomer() { return customer; }
    public AccountType getType() { return type; }
    public BigDecimal getBalance() { return balance; }
}
