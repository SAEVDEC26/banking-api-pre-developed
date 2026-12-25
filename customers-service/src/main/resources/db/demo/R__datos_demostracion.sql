-- Clientes ficticios. En una base nueva quedan con los ids 1 (Lucía) y 2 (Carlos), los que usan los demás servicios.
INSERT INTO customers (name, email)
VALUES ('Lucía Méndez', 'lucia.mendez@example.com'),
       ('Carlos Pérez', 'carlos.perez@example.com')
ON CONFLICT (email) DO NOTHING;
