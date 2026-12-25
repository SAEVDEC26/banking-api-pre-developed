-- Para reintentar un aviso hay que conservar su texto y saber cuándo toca el siguiente intento.
ALTER TABLE notifications ADD COLUMN subject VARCHAR(150) DEFAULT '' NOT NULL;
ALTER TABLE notifications ADD COLUMN body VARCHAR(1000) DEFAULT '' NOT NULL;
ALTER TABLE notifications ADD COLUMN next_attempt_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX ix_notifications_next_attempt ON notifications (status, next_attempt_at);
