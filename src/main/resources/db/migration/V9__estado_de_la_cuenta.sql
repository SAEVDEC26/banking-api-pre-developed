-- Estado de la cuenta; las existentes quedan activas. Una cuenta cerrada no puede tener saldo.
ALTER TABLE accounts ADD COLUMN status VARCHAR(10) DEFAULT 'ACTIVE' NOT NULL;
ALTER TABLE accounts ADD CONSTRAINT ck_accounts_status CHECK (status IN ('ACTIVE', 'BLOCKED', 'CLOSED'));
ALTER TABLE accounts ADD CONSTRAINT ck_accounts_closed CHECK (status <> 'CLOSED' OR balance = 0);
