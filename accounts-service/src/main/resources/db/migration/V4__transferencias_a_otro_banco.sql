-- Fondos retenidos: siguen en el saldo, pero no se pueden usar. Disponible = balance - held.
ALTER TABLE accounts ADD COLUMN held NUMERIC(19, 2) DEFAULT 0 NOT NULL;
ALTER TABLE accounts ADD CONSTRAINT ck_accounts_held CHECK (held >= 0 AND held <= balance);

-- Estado de cada transferencia a otro banco: sin él, una caída dejaría fondos retenidos y nadie lo sabría.
CREATE TABLE interbank_transfers (
    id              UUID PRIMARY KEY,
    account_id      BIGINT                   NOT NULL,
    holder_id       BIGINT                   NOT NULL,
    bank_code       VARCHAR(10)              NOT NULL,
    target_account  VARCHAR(20)              NOT NULL,
    amount          NUMERIC(19, 2)           NOT NULL,
    currency        VARCHAR(3)               NOT NULL,
    status          VARCHAR(20)              NOT NULL,
    -- Respuesta del otro banco. NULL: todavía no contestó.
    accepted        BOOLEAN,
    reason          VARCHAR(200),
    failed_attempts INTEGER                  NOT NULL,
    idempotency_key VARCHAR(64)              NOT NULL,
    trace_id        VARCHAR(64),
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_interbank_transfers_account FOREIGN KEY (account_id) REFERENCES accounts (id),
    CONSTRAINT ck_interbank_transfers_amount CHECK (amount > 0),
    CONSTRAINT ck_interbank_transfers_status CHECK (status IN
        ('FUNDS_HELD', 'SENT', 'COMPLETED', 'COMPENSATING', 'CANCELLED', 'UNDER_REVIEW')),
    CONSTRAINT uk_interbank_transfers_idempotency_key UNIQUE (idempotency_key)
);

CREATE INDEX ix_interbank_transfers_status ON interbank_transfers (status, updated_at);
