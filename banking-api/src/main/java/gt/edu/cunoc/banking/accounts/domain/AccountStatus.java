package gt.edu.cunoc.banking.accounts.domain;

// ACTIVE opera con normalidad; BLOCKED no admite operaciones, pero se puede reactivar; CLOSED es definitivo.
public enum AccountStatus {
    ACTIVE,
    BLOCKED,
    CLOSED
}
