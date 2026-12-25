package gt.edu.cunoc.banking.accounts.domain;

// Raíz del agregado: protege la invariante «el saldo nunca es negativo» y que lo retenido no se use dos veces.
// Conoce al cliente solo por su id. La moneda de la cuenta es la de su saldo.
public class Account {
    private final Long id;
    private final Long customerId;
    private final AccountType type;
    private Money balance;
    private Money held;   // parte del saldo apartada para transferencias a otro banco
    private AccountStatus status;

    public Account(Long customerId, AccountType type, Currency currency) {
        this(null, customerId, type, Money.zero(currency), AccountStatus.ACTIVE);
    }

    public Account(Long id, Long customerId, AccountType type, Money balance, AccountStatus status) {
        this(id, customerId, type, balance, Money.zero(balance.currency()), status);
    }

    public Account(Long id, Long customerId, AccountType type, Money balance, Money held, AccountStatus status) {
        this.id = id;
        this.customerId = customerId;
        this.type = type;
        this.balance = balance;
        this.held = held;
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
        requireAvailable(amount);
        balance = balance.minus(amount);
    }

    // SAGA, paso 1: aparta el dinero sin sacarlo de la cuenta.
    public void hold(Money amount) {
        requireActive();
        requirePositive(amount);
        requireAvailable(amount);
        held = held.plus(amount);
    }

    // SAGA, paso final: el otro banco aceptó. No exige cuenta activa: el dinero ya salió, aunque después se
    // haya bloqueado la cuenta.
    public void confirmHold(Money amount) {
        held = held.minus(amount);
        balance = balance.minus(amount);
    }

    // SAGA, compensación: el otro banco rechazó. El saldo no cambia; vuelve a estar disponible.
    public void releaseHold(Money amount) {
        held = held.minus(amount);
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
    public Money getHeld() { return held; }

    public Money getAvailable() { return balance.minus(held); }

    public Currency getCurrency() { return balance.currency(); }
    public AccountStatus getStatus() { return status; }

    private void requireActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(status);
        }
    }

    private void requireAvailable(Money amount) {
        if (getAvailable().isLessThan(amount)) {
            throw new InsufficientFundsException();
        }
    }

    private static void requirePositive(Money amount) {
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("El monto debe ser mayor que cero");
        }
    }
}
