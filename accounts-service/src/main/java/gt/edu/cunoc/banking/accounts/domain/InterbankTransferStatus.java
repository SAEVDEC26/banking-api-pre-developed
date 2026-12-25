package gt.edu.cunoc.banking.accounts.domain;

public enum InterbankTransferStatus {
    FUNDS_HELD,     // fondos retenidos: falta la respuesta del otro banco
    SENT,           // el otro banco aceptó: falta confirmar el débito. Punto de no retorno
    COMPLETED,
    COMPENSATING,   // el otro banco rechazó: falta liberar los fondos
    CANCELLED,
    UNDER_REVIEW    // sin respuesta a tiempo, o el paso final falló varias veces: los fondos siguen retenidos
}
