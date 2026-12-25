-- La base rechaza un saldo negativo aunque una regla de la aplicación falle o se omita.
ALTER TABLE accounts
    ADD CONSTRAINT ck_accounts_balance CHECK (balance >= 0);
