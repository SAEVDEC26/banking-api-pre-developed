package gt.edu.cunoc.banking.accounts.infrastructure.persistence;

import gt.edu.cunoc.banking.accounts.domain.AccountType;
import gt.edu.cunoc.banking.accounts.domain.Currency;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "accounts")
class AccountJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Referencia por identidad: la tabla customers es de otro módulo.
    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private AccountType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Currency currency;

    protected AccountJpaEntity() { }

    public AccountJpaEntity(Long id, Long customerId, AccountType type, BigDecimal balance, Currency currency) {
        this.id = id;
        this.customerId = customerId;
        this.type = type;
        this.balance = balance;
        this.currency = currency;
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public AccountType getType() { return type; }
    public BigDecimal getBalance() { return balance; }
    public Currency getCurrency() { return currency; }
}
