-- Datos ficticios de demostración: solo con el perfil demo (application-demo.properties).
-- Migración repetible: se vuelve a ejecutar cuando cambia su contenido, por eso es idempotente.
INSERT INTO customers (name, email)
VALUES ('Lucía Méndez', 'lucia.mendez@example.com'),
       ('Carlos Pérez', 'carlos.perez@example.com')
ON CONFLICT (email) DO NOTHING;

-- ORDER BY d.n: en una base nueva los ids quedan fijos (Lucía: 1 monetaria y 2 de ahorro, en GTQ;
-- Carlos: 3 de ahorro en GTQ y 4 monetaria en USD).
INSERT INTO accounts (customer_id, account_type, balance, currency)
SELECT c.id, d.account_type, d.balance, d.currency
FROM (VALUES (1, 'lucia.mendez@example.com', 'CHECKING',  250.00, 'GTQ'),
             (2, 'lucia.mendez@example.com', 'SAVINGS',  1500.00, 'GTQ'),
             (3, 'carlos.perez@example.com', 'SAVINGS',   500.00, 'GTQ'),
             (4, 'carlos.perez@example.com', 'CHECKING',  100.00, 'USD')) AS d (n, email, account_type, balance, currency)
JOIN customers c ON c.email = d.email
WHERE NOT EXISTS (SELECT 1 FROM accounts a
                  WHERE a.customer_id = c.id AND a.account_type = d.account_type)
ORDER BY d.n;

-- Usuarios ficticios (contraseña de demostración: Demo#2026). Solo el hash BCrypt queda en la base.
INSERT INTO app_users (username, password_hash, role, customer_id)
SELECT u.username, u.password_hash, u.role, c.id
FROM (VALUES ('cajero', '$2a$10$lZvS5y84YJtzwQkXL3jt7OuPNG5l3tecajC92x6hUmTrc3Yugr/sS', 'TELLER',   NULL),
             ('lucia',  '$2a$10$inV/CMAx6cK5Vw.gEebRGuwtMWiU8PLVSDC2TcMR0QRo/LOlVwWLK', 'CUSTOMER', 'lucia.mendez@example.com'),
             ('carlos', '$2a$10$JPhE9uxcPac3LdQHXI/Ade2.YjEfMtSRKhbXBWsksJcXntoMeYuTu', 'CUSTOMER', 'carlos.perez@example.com'))
     AS u (username, password_hash, role, email)
LEFT JOIN customers c ON c.email = u.email
ON CONFLICT (username) DO NOTHING;
