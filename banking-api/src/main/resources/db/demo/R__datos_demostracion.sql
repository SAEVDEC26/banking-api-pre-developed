-- Datos ficticios de demostración: solo con el perfil demo (application-demo.properties).
-- Migración repetible: se vuelve a ejecutar cuando cambia su contenido, por eso es idempotente.
-- Los clientes 1 (Lucía) y 2 (Carlos) los crea customers-service en su propia base.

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

-- Usuarios ficticios (contraseña de demostración: Demo#2026). Solo el hash BCrypt queda en la base.
INSERT INTO app_users (username, password_hash, role, customer_id)
VALUES ('cajero', '$2a$10$lZvS5y84YJtzwQkXL3jt7OuPNG5l3tecajC92x6hUmTrc3Yugr/sS', 'TELLER',   NULL),
       ('lucia',  '$2a$10$inV/CMAx6cK5Vw.gEebRGuwtMWiU8PLVSDC2TcMR0QRo/LOlVwWLK', 'CUSTOMER', 1),
       ('carlos', '$2a$10$JPhE9uxcPac3LdQHXI/Ade2.YjEfMtSRKhbXBWsksJcXntoMeYuTu', 'CUSTOMER', 2)
ON CONFLICT (username) DO NOTHING;
