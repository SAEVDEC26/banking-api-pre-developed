package gt.edu.cunoc.banking.accounts.domain;

// Raíz del agregado: protege la invariante «el saldo nunca es negativo».
// Conoce al cliente solo por su id. La moneda de la cuenta es la de su saldo.
public class Account {
    private final Long id;
    private final Long customerId;
    private final AccountType type;
    private Money balance;

    public Account(Long customerId, AccountType type, Currency currency) {
        this(null, customerId, type, Money.zero(currency));
    }

    public Account(Long id, Long customerId, AccountType type, Money balance) {
        this.id = id;
        this.customerId = customerId;
        this.type = type;
        this.balance = balance;
    }

    public void deposit(Money amount) {
        requirePositive(amount);
        balance = balance.plus(amount);   // Money rechaza otra moneda
    }

    public void withdraw(Money amount) {
        requirePositive(amount);
        if (balance.isLessThan(amount)) {
            throw new InsufficientFundsException();
        }
        balance = balance.minus(amount);
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public AccountType getType() { return type; }
    public Money getBalance() { return balance; }
    public Currency getCurrency() { return balance.currency(); }

    private static void requirePositive(Money amount) {
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("El monto debe ser mayor que cero");
        }
    }
}
