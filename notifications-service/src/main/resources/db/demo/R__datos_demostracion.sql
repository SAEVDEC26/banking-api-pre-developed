-- Los clientes de demostración ya existían antes de que este servicio empezara a escuchar eventos:
-- su contacto se carga una vez (en un sistema real sería la carga inicial al separar el servicio).
INSERT INTO contacts (customer_id, name, email, updated_at)
VALUES (1, 'Lucía Méndez', 'lucia.mendez@example.com', TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00+00'),
       (2, 'Carlos Pérez', 'carlos.perez@example.com', TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00+00')
ON CONFLICT (customer_id) DO NOTHING;
