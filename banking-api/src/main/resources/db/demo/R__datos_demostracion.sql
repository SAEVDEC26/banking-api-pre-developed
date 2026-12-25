-- Datos ficticios de demostración: solo con el perfil demo (application-demo.properties).
-- Migración repetible: se vuelve a ejecutar cuando cambia su contenido, por eso es idempotente.
-- Los clientes 1 (Lucía) y 2 (Carlos) y sus cuentas los crean customers-service y accounts-service.

-- Usuarios ficticios (contraseña de demostración: Demo#2026). Solo el hash BCrypt queda en la base.
INSERT INTO app_users (username, password_hash, role, customer_id)
VALUES ('cajero', '$2a$10$lZvS5y84YJtzwQkXL3jt7OuPNG5l3tecajC92x6hUmTrc3Yugr/sS', 'TELLER',   NULL),
       ('lucia',  '$2a$10$inV/CMAx6cK5Vw.gEebRGuwtMWiU8PLVSDC2TcMR0QRo/LOlVwWLK', 'CUSTOMER', 1),
       ('carlos', '$2a$10$JPhE9uxcPac3LdQHXI/Ade2.YjEfMtSRKhbXBWsksJcXntoMeYuTu', 'CUSTOMER', 2)
ON CONFLICT (username) DO NOTHING;
