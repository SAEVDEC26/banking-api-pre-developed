-- Cada cuenta tiene una moneda; las existentes quedan en quetzales.
ALTER TABLE accounts
    ADD COLUMN currency VARCHAR(3) DEFAULT 'GTQ' NOT NULL;
ALTER TABLE accounts
    ADD CONSTRAINT ck_accounts_currency CHECK (currency IN ('GTQ', 'USD'));

-- Tasa aplicada en una transferencia entre monedas (null si ambas cuentas tienen la misma moneda).
ALTER TABLE movements
    ADD COLUMN exchange_rate NUMERIC(19, 6);
ALTER TABLE movements
    ADD CONSTRAINT ck_movements_exchange_rate CHECK (exchange_rate IS NULL OR exchange_rate > 0);
