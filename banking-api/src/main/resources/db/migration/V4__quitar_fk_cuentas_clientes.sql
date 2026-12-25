-- V4: accounts deja de depender del esquema de customers (ADR-0008).
-- La existencia del titular se valida con ICustomerLookup (customers.application.api).
-- Se conservan la columna customer_id y su índice; la llave movements -> accounts (V3) no cambia.
ALTER TABLE accounts DROP CONSTRAINT fk_accounts_customer;
