#!/bin/sh
# Una base y un usuario por servicio, en el mismo servidor. Se ejecuta en cada `docker compose up` y no hace nada
# si ya existen, así que también sirve con un volumen creado antes de separar los servicios.
set -eu

create_database() {   # nombre (de la base y del usuario) y contraseña
  : "${2:?Falta la contraseña de la base $1 en .env}"
  psql -v ON_ERROR_STOP=1 -v name="$1" -v password="$2" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN', :'name')
 WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = :'name') \gexec
SELECT format('ALTER ROLE %I PASSWORD %L', :'name', :'password') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'name', :'name')
 WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = :'name') \gexec
-- Solo su dueño puede conectarse: un servicio no puede leer la base de otro.
SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', :'name') \gexec
SQL
}

# La base original también se cierra a los usuarios nuevos.
psql -v ON_ERROR_STOP=1 -c "REVOKE CONNECT ON DATABASE banking FROM PUBLIC"

create_database notifications "${NOTIFICATIONS_DB_PASSWORD:-}"
create_database customers "${CUSTOMERS_DB_PASSWORD:-}"
create_database accounts "${ACCOUNTS_DB_PASSWORD:-}"
create_database interbank "${INTERBANK_DB_PASSWORD:-}"
