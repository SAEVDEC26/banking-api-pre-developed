package gt.edu.cunoc.banking.accounts.domain;

// Raíz del agregado: protege la invariante «el saldo nunca es negativo».
// Conoce al cliente solo por su id. La moneda de la cuenta es la de su saldo.
public class Account {
    private final Long id;
    private final Long customerId;
    private final AccountType type;
    private Money balance;
    private AccountStatus status;

    public Account(Long customerId, AccountType type, Currency currency) {
        this(null, customerId, type, Money.zero(currency), AccountStatus.ACTIVE);
    }

    public Account(Long id, Long customerId, AccountType type, Money balance, AccountStatus status) {
        this.id = id;
        this.customerId = customerId;
        this.type = type;
        this.balance = balance;
        this.status = status;
    }

    public void deposit(Money amount) {
        requireActive();
        requirePositive(amount);
        balance = balance.plus(amount);   // Money rechaza otra moneda
    }

    public void withdraw(Money amount) {
        requireActive();
        requirePositive(amount);
        if (balance.isLessThan(amount)) {
            throw new InsufficientFundsException();
        }
        balance = balance.minus(amount);
    }

    // Devuelve false si la cuenta ya tenía ese estado. Cerrar es definitivo y exige saldo cero.
    public boolean changeStatus(AccountStatus target) {
        if (status == target) {
            return false;
        }
        if (status == AccountStatus.CLOSED) {
            throw new AccountNotActiveException(status);
        }
        if (target == AccountStatus.CLOSED && balance.isPositive()) {
            throw new AccountNotEmptyException();
        }
        status = target;
        return true;
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public AccountType getType() { return type; }
    public Money getBalance() { return balance; }
    public Currency getCurrency() { return balance.currency(); }
    public AccountStatus getStatus() { return status; }

    private void requireActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(status);
        }
    }

    private static void requirePositive(Money amount) {
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("El monto debe ser mayor que cero");
        }
    }
}
