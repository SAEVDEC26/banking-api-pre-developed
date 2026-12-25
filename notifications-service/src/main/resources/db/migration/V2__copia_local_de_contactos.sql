-- Copia de lo único que este servicio necesita de cada cliente. Se mantiene con los eventos de customers.
CREATE TABLE contacts (
    customer_id BIGINT                   PRIMARY KEY,
    name        VARCHAR(120)             NOT NULL,
    email       VARCHAR(254)             NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL
);
