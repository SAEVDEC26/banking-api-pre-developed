-- Consumidor idempotente: qué eventos procesó ya cada cola de este servicio.
CREATE TABLE processed_events (
    consumer     VARCHAR(100)             NOT NULL,
    event_id     UUID                     NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_processed_events PRIMARY KEY (consumer, event_id)
);
