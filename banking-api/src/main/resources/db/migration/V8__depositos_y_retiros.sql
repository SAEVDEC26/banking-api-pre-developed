-- Un movimiento ya no nace solo de una transferencia: se guarda la operación que lo originó.
ALTER TABLE movements ALTER COLUMN transfer_id DROP NOT NULL;
ALTER TABLE movements ADD COLUMN operation VARCHAR(20) DEFAULT 'TRANSFER' NOT NULL;
ALTER TABLE movements ADD CONSTRAINT ck_movements_operation
    CHECK (operation IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER'));
ALTER TABLE movements ADD CONSTRAINT ck_movements_transfer
    CHECK (operation <> 'TRANSFER' OR transfer_id IS NOT NULL);

-- Saldo que quedó después del movimiento (null en los anteriores a esta migración).
ALTER TABLE movements ADD COLUMN balance_after NUMERIC(19, 2);

-- Clave que envía el cliente para reintentar sin repetir la operación: la base garantiza que es única.
ALTER TABLE movements ADD COLUMN idempotency_key VARCHAR(64);
ALTER TABLE movements ADD CONSTRAINT uk_movements_idempotency_key UNIQUE (idempotency_key);
