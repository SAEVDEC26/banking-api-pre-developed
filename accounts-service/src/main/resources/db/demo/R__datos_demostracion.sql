-- Cuentas ficticias de los clientes 1 (Lucía) y 2 (Carlos), que existen en customers-service.
-- ORDER BY d.n: en una base nueva los ids quedan fijos (Lucía: 1 monetaria y 2 de ahorro, en GTQ;
-- Carlos: 3 de ahorro en GTQ y 4 monetaria en USD).
INSERT INTO accounts (customer_id, account_type, balance, currency)
SELECT d.customer_id, d.account_type, d.balance, d.currency
FROM (VALUES (1, 1, 'CHECKING',  250.00, 'GTQ'),
             (2, 1, 'SAVINGS',  1500.00, 'GTQ'),
             (3, 2, 'SAVINGS',   500.00, 'GTQ'),
             (4, 2, 'CHECKING',  100.00, 'USD')) AS d (n, customer_id, account_type, balance, currency)
WHERE NOT EXISTS (SELECT 1 FROM accounts a
                  WHERE a.customer_id = d.customer_id AND a.account_type = d.account_type)
ORDER BY d.n;
