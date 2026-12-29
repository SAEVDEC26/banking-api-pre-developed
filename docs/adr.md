# Banking API — Propuesta de ADR de la primera versión

Software Avanzado · USAC · CUNOC · Ingeniería en Ciencias y Sistemas
Sesión del 3 de diciembre de 2026

> Propuesta de referencia para el docente: registra como ADR las decisiones que ya se tomaron en la primera versión de `banking-api-pre-developed`. Se desarrollará con el grupo en el laboratorio; no forma parte de las diapositivas. Cada ADR sigue el formato visto en clase (ADR-0001). ADR-0001 conserva el contenido presentado; los demás quedan en estado **Propuesto** para discutirlos y aceptarlos en el laboratorio. Al versionarlos en un repositorio, cada uno puede ir en su propio archivo, por ejemplo `docs/adr/0002-persistencia-jpa-h2.md`.

## Índice

| ADR | Decisión | Estado |
|---|---|---|
| [0001](#adr-0001--adoptar-un-backend-monolítico-inicialmente) | Backend monolítico con capas tradicionales | Aceptado |
| [0002](#adr-0002--persistencia-con-spring-data-jpa-y-h2-en-memoria) | Spring Data JPA con H2 en memoria | Propuesto |
| [0003](#adr-0003--contratos-http-con-dto-separados-de-las-entidades) | DTOs (records) separados de las entidades | Propuesto |
| [0004](#adr-0004--simular-las-integraciones-externas-dentro-del-backend) | Integraciones externas simuladas en el backend | Propuesto |
| [0005](#adr-0005--unicidad-del-correo-mediante-restricción-de-base-de-datos) | Unicidad del correo con restricción de base de datos | Propuesto |
| [0006](#adr-0006--manejo-de-errores-local-en-cada-controlador) | Manejo de errores local en cada controlador | Propuesto |
| [0007](#adr-0007--prototipo-sin-autenticación-limitado-a-la-máquina-local) | Prototipo sin autenticación, solo en la máquina local | Propuesto |
| [0008](#adr-0008--propiedad-de-datos-por-módulo) | Propiedad de datos por módulo: `accounts` referencia al titular por id | Propuesto |
| [0009](#adr-0009--comunicación-entre-módulos-por-api-pública-y-eventos-después-del-commit) | Comunicación entre módulos por API pública y eventos después del commit | Propuesto |
| [0010](#adr-0010--versión-de-la-api-en-el-segmento-de-ruta) | Versión de la API en el segmento de ruta (`/api/v1`) | Propuesto |
| [0011](#adr-0011--estado-de-cuenta-en-pdf-por-negociación-de-contenido-con-openpdf) | Estado de cuenta en PDF por negociación de contenido, con OpenPDF | Propuesto |
| [0012](#adr-0012--tipo-de-cambio-de-un-servicio-externo-consultado-fuera-de-la-transacción) | Tipo de cambio de un servicio externo, consultado fuera de la transacción | Propuesto |
| [0013](#adr-0013--fotografías-en-un-almacenamiento-compatible-con-s3-rustfs) | Fotografías en un almacenamiento compatible con S3 (RustFS) | Propuesto |
| [0014](#adr-0014--saldo-con-bloqueo-de-fila-y-clave-de-idempotencia) | Bloqueo de fila y `Idempotency-Key` en las operaciones de dinero | Propuesto |
| [0015](#adr-0015--reportes-y-bitácora-alimentados-por-eventos) | Reporte diario y bitácora de auditoría que se actualizan con eventos | Propuesto |
| [0016](#adr-0016--entrada-única-con-spring-cloud-gateway-y-descubrimiento-con-eureka) | Entrada única con Gateway (JWT y `traceId`) y descubrimiento con Eureka | Propuesto |
| [0017](#adr-0017--configuración-compartida-con-spring-cloud-config) | Config Server con una carpeta del repositorio, sin secretos | Propuesto |
| [0018](#adr-0018--eventos-entre-servicios-con-rabbitmq) | RabbitMQ con un exchange `topic` y una cola por consumidor | Propuesto |
| [0019](#adr-0019--una-base-de-datos-por-servicio) | Una base y un usuario por servicio en el mismo PostgreSQL | Propuesto |
| [0020](#adr-0020--llamadas-entre-servicios-con-un-token-propio) | Token de servicio de un minuto y con destinatario en `/internal/**` | Propuesto |
| [0021](#adr-0021--resiliencia-en-las-llamadas-http-con-resilience4j) | Tiempos límite, reintentos solo en consultas y Circuit Breaker | Propuesto |
| [0022](#adr-0022--outbox-y-consumidor-idempotente) | Ningún evento se pierde ni cuenta dos veces | Propuesto |
| [0023](#adr-0023--transferencias-a-otro-banco-como-saga-por-coreografía) | SAGA por coreografía con fondos retenidos y revisión manual | Propuesto |

---

## ADR-0001 — Adoptar un backend monolítico inicialmente

**Fecha:** 2026-12-03

| Campo | Contenido |
|---|---|
| Estado | Aceptado para el ejercicio de clase. |
| Contexto | Se necesita una API de clientes y cuentas que pueda ampliarse; tiempo limitado y un equipo pequeño. |
| Alternativas | Monolito con capas; monolito modular; microservicios. |
| Decisión | Iniciar con un monolito y capas tradicionales, Spring MVC, JPA y H2 para el prototipo local. |
| Consecuencias positivas | Menos infraestructura, ejecución y depuración sencillas, retroalimentación rápida. |
| Consecuencias negativas | Límites internos por convención y riesgo de acoplamiento; H2 no conserva datos entre ejecuciones ni reproduce todas las características de PostgreSQL. |
| Revisión | Cuando se incorporen módulos, persistencia real, migraciones, seguridad y requisitos de despliegue. |

**Pregunta para el laboratorio:** ¿qué evidencia concreta nos indicaría que llegó el momento de pasar a un monolito modular?

---

## ADR-0002 — Persistencia con Spring Data JPA y H2 en memoria

**Fecha:** 2026-12-03

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | La primera versión debe registrar clientes y cuentas y ejecutarse en cualquier equipo sin instalar un motor de base de datos. El destino previsto en el diagrama C4 es PostgreSQL. |
| Alternativas | (a) JPA + H2 en memoria con esquema generado (`create-drop`). (b) JPA + PostgreSQL en Docker con migraciones Flyway. (c) `JdbcClient` con SQL explícito sobre PostgreSQL. (d) H2 en modo archivo. |
| Decisión | Usar Spring Data JPA con H2 en memoria. Hibernate genera el esquema en cada arranque (`ddl-auto=create-drop`) y `open-in-view` queda desactivado. |
| Consecuencias positivas | Cero instalación; repositorios sin SQL (`JpaRepository`, consultas derivadas); el esquema sigue a las entidades sin migraciones. |
| Consecuencias negativas | Los datos se pierden al reiniciar; H2 no reproduce todo el comportamiento de PostgreSQL; el esquema no está versionado; JPA oculta el SQL que se ejecuta. |
| Revisión | Al introducir PostgreSQL y Flyway, y al comparar JPA con `JdbcClient` en las siguientes sesiones. |

**Pregunta para el laboratorio:** ¿qué se rompería si mañana alguien edita una entidad y ya existieran datos reales?

---

## ADR-0003 — Contratos HTTP con DTO separados de las entidades

**Fecha:** 2026-12-03

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Las entidades JPA reflejan las tablas (por ejemplo, la relación `Account → Customer` es `LAZY`). La API necesita contratos estables y validables para registrar clientes y abrir cuentas. |
| Alternativas | (a) Exponer las entidades directamente. (b) DTOs como `record` con mapeo manual en el servicio. (c) DTOs con una librería de mapeo (por ejemplo, MapStruct). |
| Decisión | Definir DTOs de entrada y salida como `record` (`CustomerDtos`, `AccountDtos`), con Bean Validation en los de entrada y mapeo manual (`toResponse`) en los servicios. |
| Consecuencias positivas | El contrato HTTP no depende de la tabla; no se exponen campos internos ni relaciones perezosas; la validación queda declarada junto al contrato. |
| Consecuencias negativas | Código de mapeo repetitivo; un cambio de campo obliga a tocar entidad, DTO y mapeo. |
| Revisión | Al reorganizar por funcionalidad (VSA + REPR), donde cada endpoint tendrá su propio par petición/respuesta. |

**Pregunta para el laboratorio:** ¿qué datos de un cliente nunca deberían salir en una respuesta, aunque estén en la entidad?

---

## ADR-0004 — Simular las integraciones externas dentro del backend

**Fecha:** 2026-12-03

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | El diseño (C4 niveles 1 y 2) incluye un servicio de correo y un almacenamiento de objetos externos, pero todavía no hay proveedor elegido ni credenciales. La demostración no debe depender de servicios externos. |
| Alternativas | (a) Integrar proveedores reales (SMTP, almacenamiento de objetos en la nube). (b) Levantar sustitutos locales en contenedores. (c) Clases internas que simulan la integración y escriben en consola. (d) Lo mismo que (c), pero detrás de una interfaz para poder sustituir la implementación. |
| Decisión | Usar `EmailService` e `ImageStorageService` como clases concretas que imprimen `[EMAIL SIMULADO]` e `[IMAGEN SIMULADA]`. Para la fotografía, el cliente guarda solo una referencia (`mock://customers/{id}/{uuid}`), no el archivo. |
| Consecuencias positivas | La demostración funciona sin red ni credenciales; la integración queda aislada en una sola clase por sistema externo; la base de datos no almacena binarios. |
| Consecuencias negativas | No se prueba el comportamiento real (latencias, fallos, reintentos); al no haber interfaz, cambiar a un proveedor real implica modificar la clase (no se aplica DIP todavía); si el correo falla después de guardar, el cliente queda registrado sin bienvenida. |
| Revisión | Al integrar un proveedor real o al introducir eventos y mensajería (RabbitMQ). |

**Pregunta para el laboratorio:** ¿conviene ya extraer una interfaz `EmailSender`, o sería anticiparse (YAGNI)? ¿Qué cambia en las pruebas si existiera?

---

## ADR-0005 — Unicidad del correo mediante restricción de base de datos

**Fecha:** 2026-12-03

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Regla de negocio: no puede haber dos clientes con el mismo correo. `Ana@Example.com` y `ana@example.com` son el mismo buzón. |
| Alternativas | (a) Consultar si el correo existe antes de guardar (`existsByEmail`). (b) Restricción `UNIQUE` en la base de datos y traducir la violación a HTTP. (c) Ambas: consulta previa para dar un mensaje claro y restricción como garantía. |
| Decisión | Normalizar el correo (sin espacios externos y en minúsculas) en `CustomerService` y declarar `unique = true` en la columna. La violación (`DataIntegrityViolationException`) se responde como `409 Conflict`. |
| Consecuencias positivas | La garantía la da la base de datos, también ante dos peticiones simultáneas; una sola regla de normalización. |
| Consecuencias negativas | El mensaje es genérico («Conflicto de datos del cliente») porque cualquier violación de integridad produce el mismo 409; la regla depende de la restricción del esquema, que hoy genera Hibernate. |
| Revisión | Al introducir migraciones (la restricción debe quedar explícita en el script) o si se requiere un mensaje específico por campo. |

**Pregunta para el laboratorio:** con la alternativa (a) sola, ¿qué pasa si dos personas registran el mismo correo al mismo tiempo?

---

## ADR-0006 — Manejo de errores local en cada controlador

**Fecha:** 2026-12-03

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | La API debe responder 400, 404 y 409 con un mensaje comprensible. Todavía hay solo dos controladores. |
| Alternativas | (a) `@ExceptionHandler` dentro de cada controlador con cuerpo `{"error": "..."}`. (b) Un manejador global con `@RestControllerAdvice`. (c) Problem Details (RFC 9457) con un manejador global. |
| Decisión | Usar `@ExceptionHandler` en cada controlador. Los servicios lanzan excepciones estándar de Java (`NoSuchElementException`, `IllegalArgumentException`) y el controlador las traduce a HTTP. |
| Consecuencias positivas | Muestra de forma explícita la traducción de excepciones a códigos HTTP; el servicio no conoce HTTP. |
| Consecuencias negativas | Manejadores duplicados entre controladores (viola DRY). Formatos de error inconsistentes: los errores que Spring resuelve antes del controlador (JSON mal formado, tipo de cuenta desconocido) usan el formato por defecto `timestamp/status/error/path`. Se filtran mensajes internos: `GET /api/customers/abc` responde `{"error":"For input string: \"abc\""}` porque el `NumberFormatException` es un `IllegalArgumentException`. Usar excepciones genéricas de Java mezcla errores de negocio con errores técnicos. |
| Revisión | En la sesión de manejo global de errores, contratos y Problem Details. |

**Pregunta para el laboratorio:** el hallazgo de `/api/customers/abc`, ¿es un error de código o una consecuencia de la decisión? ¿Qué excepciones propias del dominio crearían?

> Evidencia: los casos de esta tabla se observaron con la API en ejecución el 3 de diciembre de 2026 y están documentados en `docs/openapi.yaml` (en el historial de Git; hoy, `docs/openapi/`).

---

## ADR-0007 — Prototipo sin autenticación limitado a la máquina local

**Fecha:** 2026-12-03

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | La seguridad (Spring Security y JWT) se trabaja más adelante en el curso. La API maneja datos de clientes, aunque en esta etapa son ficticios. |
| Alternativas | (a) Agregar autenticación desde la primera versión. (b) API abierta y accesible desde la red. (c) API abierta, pero escuchando solo en `127.0.0.1` y con datos ficticios. |
| Decisión | No incluir autenticación en esta versión y limitar la escucha a la máquina local (`server.address=127.0.0.1`). Solo se usan datos ficticios y se limita el tamaño de carga (2 MB por archivo, 3 MB por petición). |
| Consecuencias positivas | Menos complejidad para enfocarse en capas y persistencia; el riesgo queda acotado al equipo local. |
| Consecuencias negativas | Cualquier proceso local puede consultar y modificar datos; no hay autorización por recurso ni auditoría; la validación de imágenes confía en el `Content-Type` declarado por el cliente. |
| Revisión | Antes de exponer la API en red o desplegarla, y en la sesión de Spring Security. |

**Pregunta para el laboratorio:** ¿qué tendría que cambiar como mínimo antes de poder publicar esta API en un contenedor accesible desde internet?

---

## ADR-0008 — Propiedad de datos por módulo

**Fecha:** 2026-12-15

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | `accounts` valida al titular con `ICustomerLookup`, pero `AccountJpaEntity` mantenía `@ManyToOne` hacia `CustomerJpaEntity`, `AccountPersistenceAdapter` usaba `CustomerJpaRepository` y la tabla `accounts` tenía la llave foránea `fk_accounts_customer` hacia `customers`. Un cambio en la persistencia de clientes rompía cuentas. |
| Alternativas | Sobre los datos (combinables): (a) tablas con dueño en una sola base; (b) un esquema por módulo; (c) permisos de base de datos separados por módulo; (d) conservar o (e) eliminar la llave foránea entre módulos. |
| Decisión | Código: `AccountJpaEntity` guarda `customerId` (`Long`) sin relación JPA; la existencia del titular se valida con `ICustomerLookup`; solo `customers` lee y escribe la tabla `customers`. Datos: una base con tablas con dueño (a) y se elimina la llave foránea `accounts → customers` (e) con `V4__quitar_fk_cuentas_clientes.sql`. |
| Consecuencias positivas | Los módulos cambian su persistencia por separado; la dependencia entre módulos es visible en una interfaz (`customers.core.moduleapi`) y se puede verificar con una búsqueda de importaciones. |
| Consecuencias negativas | La base ya no impide una cuenta con un titular inexistente: la garantía pasa a la aplicación. Se acepta porque la API no elimina clientes. |
| Revisión | Si se agrega la baja de clientes, cambia el modelo de datos o se separan despliegues o bases. |

**Pregunta para el laboratorio:** ¿qué alternativa elegirían si la API permitiera eliminar clientes?

---

## ADR-0009 — Comunicación entre módulos por API pública y eventos después del commit

**Fecha:** 2026-12-15

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Hay tres módulos (`customers`, `accounts`, `notifications`) en un solo despliegue. `accounts` necesita saber si existe un titular; `notifications` debe avisar del registro de clientes y de las transferencias. Un envío de correo puede fallar y no debe revertir la operación que lo originó. |
| Alternativas | (a) Importar libremente clases de otros módulos. (b) Solo llamadas síncronas a una interfaz pública. (c) Interfaz pública para consultas y eventos en proceso, escuchados después del commit, para reaccionar a hechos. (d) Mensajería externa (broker) entre módulos. |
| Decisión | (c). Lo que un módulo ofrece a otros vive en `<modulo>/core/moduleapi` (interfaces, `record`, eventos y excepciones públicas); ningún módulo importa otra cosa de otro. `customers` publica `CustomerRegistered` y `accounts` publica `TransferCompleted`; `notifications` los escucha con `@TransactionalEventListener` y `REQUIRES_NEW`, y registra cada aviso como `ENVIADA` o `FALLIDA`. |
| Consecuencias positivas | Dependencias visibles y sin ciclos (`notifications → customers.api, accounts.api`; nadie depende de `notifications`); un fallo de correo no revierte un registro ni una transferencia; el límite se puede comprobar con una búsqueda de importaciones o una prueba de arquitectura. |
| Consecuencias negativas | Los eventos en proceso se pierden si la aplicación se detiene entre el commit y el listener (no hay *outbox*); el aviso `PENDIENTE` casi no se observa porque el registro y el resultado se guardan en la misma transacción; la regla de importaciones no la impone el compilador. |
| Revisión | Si se separan despliegues, se necesitan reintentos garantizados (*outbox*) o se agrega una prueba de arquitectura (ArchUnit o Spring Modulith). |

**Pregunta para el laboratorio:** ¿qué tendría que cambiar si `notifications` se desplegara como un servicio aparte?

---

## ADR-0010 — Versión de la API en el segmento de ruta

**Fecha:** 2026-12-18

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | La API se va a dividir en servicios que tendrán clientes propios (otros servicios, un gateway). Un cambio incompatible en un contrato no puede obligar a todos los clientes a actualizarse el mismo día. Hasta ahora las rutas no llevaban versión. |
| Alternativas | (a) Sin versión: cada cambio incompatible rompe a los clientes. (b) Versión en el segmento de ruta (`/api/v1/customers`). (c) Versión en una cabecera (`API-Version: 1`). (d) Versión en el tipo de medio (`Accept: application/vnd.banking.v1+json`). (e) Versión en un parámetro de consulta (`?version=1`). |
| Decisión | (b), con el soporte nativo de Spring Framework 7 (`ApiVersionConfigurer.usePathSegment`). Cada endpoint declara `version = "1"`; las versiones soportadas se listan en `shared/ApiVersioningConfig`. Actuator y la documentación OpenAPI quedan sin versión. La versión solo se escribe `v1`: `v1.0` o `v01` responden 400, porque las reglas de seguridad comparan la ruta exacta. |
| Consecuencias positivas | La versión se ve en la URL, en los logs y en el gateway; se puede enrutar por prefijo; una versión no soportada responde 400 con Problem Details en lugar de un 404 ambiguo. |
| Consecuencias negativas | Cambio incompatible inmediato: las rutas sin versión dejan de responder (404). La URL de un recurso cambia entre versiones aunque el recurso sea el mismo. Cada endpoint repite `v{version}` y `version = "1"`. |
| Revisión | Al publicar `v2` de un endpoint: mantener `v1` mientras existan clientes (con aviso de obsolescencia) y quitarla después. |

---

## ADR-0011 — Estado de cuenta en PDF por negociación de contenido, con OpenPDF

**Fecha:** 2026-12-18

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Los clientes piden el estado de cuenta para imprimirlo o adjuntarlo. Los datos son los mismos que ya entrega el JSON; cambia la forma. La biblioteca de PDF trae una licencia que también se distribuye con la imagen de la API. |
| Alternativas | Ruta: (a) ruta aparte (`/statement.pdf`); (b) la misma ruta con negociación por `Accept`. Biblioteca: (c) iText 9 (AGPL: obliga a publicar el código del servicio); (d) Apache PDFBox (Apache 2.0, de bajo nivel); (e) OpenHTMLtoPDF con plantillas HTML (LGPL); (f) OpenPDF (LGPL/MPL, documento construido desde código). |
| Decisión | (b) y (f). Dos métodos en `AccountStatementEndpoint` con la misma ruta y distinto `produces`; el caso de uso no cambia. `AccountStatementPdfRenderer` (en `statement/http`, porque es presentación) arma el documento con OpenPDF. |
| Consecuencias positivas | Un recurso, varias representaciones: el contrato de datos y las reglas de acceso son los mismos. El renderizador se prueba leyendo el texto del PDF. Licencia compatible con un servicio cerrado. |
| Consecuencias negativas | El diseño del documento está en código Java: cambiar el formato requiere recompilar. El PDF se genera en memoria (adecuado para estados de cuenta de pocas páginas). OpenPDF 4.x exige Java 25. |
| Revisión | Si el diseño lo debe mantener alguien que no programa: plantillas HTML con OpenHTMLtoPDF. Si los reportes crecen: generarlos en segundo plano y guardarlos en el almacenamiento S3. |

---

## ADR-0012 — Tipo de cambio de un servicio externo, consultado fuera de la transacción

**Fecha:** 2026-12-18

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Las cuentas pueden estar en GTQ o en USD. Una transferencia entre monedas necesita el tipo de cambio del día, que el banco no calcula: lo publica una fuente externa. Esa fuente puede tardar o fallar, y la API no debe quedar bloqueada ni dejar transferencias a medias. |
| Alternativas | (a) Tasa fija en la configuración. (b) Tabla de tasas cargada a mano. (c) Consulta HTTP a un proveedor (Frankfurter, API pública sin clave) en cada transferencia entre monedas. (d) Proceso programado que copia las tasas a la base. |
| Decisión | (c). Puerto `IExchangeRateProvider` en el slice `transfer`; adaptador `FrankfurterExchangeRateAdapter` con `RestClient` y tiempos máximos de conexión y lectura configurables (`banking.exchange-rate.*`). La consulta se hace **antes** de abrir la transacción (`TransactionOperations`), para no retener una conexión de la base mientras se espera la respuesta. Cualquier falla del proveedor se traduce a `ExchangeRateUnavailableException` → 503 con Problem Details, sin movimientos. La conversión y el redondeo (HALF_EVEN, a centavos) viven en el value object `ExchangeRate`; la tasa aplicada se guarda en cada movimiento. |
| Consecuencias positivas | El caso de uso no conoce HTTP y se prueba con un proveedor falso; el adaptador se prueba contra WireMock (respuesta válida, demora y error 500). Un proveedor lento no agota el pool de conexiones de la base. Cambiar de proveedor solo cambia el adaptador. |
| Consecuencias negativas | Las transferencias entre monedas dependen de la disponibilidad del proveedor. Entre la lectura de la tasa y la escritura pasan milisegundos: la tasa es la «vigente al iniciar». Sin reintentos ni caché todavía. Requiere internet: la imagen Docker de Frankfurter se descartó porque, al crearse, descarga el histórico de tasas y en una prueba el quetzal no apareció en 50 minutos. |
| Revisión | Si el proveedor falla seguido: caché con vigencia corta, reintentos con espera o *circuit breaker* (Resilience4j). |

---

## ADR-0013 — Fotografías en un almacenamiento compatible con S3 (RustFS)

**Fecha:** 2026-12-18

| Campo | Contenido |
|---|---|
| Estado | Propuesto. Reemplaza la parte de almacenamiento de ADR-0004 (integraciones simuladas). |
| Contexto | `MockPhotoStorage` solo generaba una referencia `mock://`: la imagen no se guardaba. Al separar servicios, ningún contenedor puede guardar archivos en su disco local (se pierden al recrearlo y no se comparten entre réplicas). La fotografía es un dato personal: no debe tener URL pública. MinIO, la opción habitual para desarrollo, archivó su repositorio comunitario en 2026. |
| Alternativas | (a) Disco local o columna `BYTEA` en PostgreSQL. (b) AWS S3 real. (c) Servidor compatible con S3 en Docker: RustFS (Apache 2.0, consola web, un contenedor), SeaweedFS (Apache 2.0, más maduro, configuración de credenciales en JSON) o Garage (AGPL). |
| Decisión | (c) con RustFS en desarrollo y pruebas, y el AWS SDK for Java v2 en el código. El puerto `IPhotoStorage` (en `customers/core/port/out`, porque lo usan subir y descargar) lo implementa `S3PhotoStorage` con `endpointOverride` y `forcePathStyle`. El bucket es privado y se crea en el primer uso; la descarga pasa por `GET /api/v1/customers/{id}/photo` con la misma regla de dueño que el resto del cliente. Las claves llegan por variables de entorno. Una falla del almacenamiento responde 503. |
| Consecuencias positivas | Mismo código para AWS S3, RustFS, SeaweedFS o Garage: solo cambia el endpoint. Los contenedores de la API quedan sin estado. La prueba del adaptador corre contra un servidor S3 real (Testcontainers). |
| Consecuencias negativas | Un contenedor más en Compose y en las pruebas. La subida va antes de la transacción: si falla el registro de la referencia, queda un objeto huérfano. La API sirve los bytes (más tráfico que una URL prefirmada). RustFS es joven; si da problemas, SeaweedFS es el plan B. |
| Revisión | Con archivos grandes o mucho tráfico: URL prefirmadas de corta duración (`S3Presigner`) en lugar de pasar los bytes por la API; limpieza periódica de objetos huérfanos. |

---

## ADR-0014 — Saldo con bloqueo de fila y clave de idempotencia

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Dos operaciones simultáneas leían el mismo saldo y la segunda escritura borraba la primera (`ConcurrentOperationsIT` lo reproduce si se quita el bloqueo). Además, un cliente que no recibe la respuesta reintenta y repetía el depósito o el retiro. |
| Alternativas | (a) Bloqueo optimista con `@Version`: no retiene la fila, pero obliga a reintentar o a devolver un conflicto. (b) Bloqueo pesimista `SELECT ... FOR UPDATE`: la segunda operación espera y lee el saldo actualizado. (c) Restar en una sola sentencia SQL: rápido, pero saca la regla de fondos del dominio. |
| Decisión | (b) con `IAccountRepository.findByIdForUpdate`; con dos cuentas se bloquea siempre primero la de menor id. Los depósitos y retiros exigen la cabecera `Idempotency-Key`, que se guarda en el movimiento con una restricción única: repetir la misma operación devuelve 200 con el resultado original, y usar la clave en otra operación, 409. |
| Consecuencias positivas | El saldo, el límite diario y el estado de la cuenta se comprueban y se escriben sin que otra operación los cambie en medio. Reintentar es seguro. |
| Consecuencias negativas | Las operaciones de una misma cuenta van una por una. El cliente debe generar y conservar la clave. Las transferencias todavía no la usan. |
| Revisión | Si una cuenta concentra muchas operaciones simultáneas (por ejemplo, la de una empresa), evaluar (a) o repartir el saldo. |

---

## ADR-0015 — Reportes y bitácora alimentados por eventos

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Un reporte que suma `movements` en cada consulta compite con las operaciones y conoce las tablas de otro módulo. La bitácora, si cada caso de uso la llama, se olvida con facilidad. |
| Alternativas | (a) Consultar las tablas de `accounts`. (b) Mantener una tabla propia con los eventos que `accounts` ya publica. |
| Decisión | (b). `reports` suma en `daily_activity` y `audit` escucha `DomainEvent`, la interfaz de todos los eventos públicos. La bitácora guarda usuario, `traceId` y el evento en JSON sin el correo. |
| Consecuencias positivas | El reporte es una lectura simple y no toca `accounts`. Un evento nuevo queda auditado sin cambiar `audit`. Los dos módulos se pueden separar sin compartir base. |
| Consecuencias negativas | El reporte va unos instantes atrás, por eso muestra `lastUpdatedAt`. Si el proceso cae entre el commit y el suscriptor, ese evento se pierde: con eventos en memoria no hay cómo recuperarlo. |
| Revisión | Al separar servicios, publicar con Outbox y consumir de forma idempotente. |

---

## ADR-0016 — Entrada única con Spring Cloud Gateway y descubrimiento con Eureka

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Al separar servicios, el cliente no debe conocer la dirección de cada uno, y las direcciones cambian con cada réplica o reinicio. |
| Alternativas | (a) Un proxy con direcciones fijas (NGINX). (b) DNS de la plataforma (Compose o Kubernetes). (c) Eureka con Spring Cloud Gateway y LoadBalancer. |
| Decisión | (c), con la variante Server WebMVC, el mismo modelo de servlets que los servicios. El Gateway publica solo `/api/**`, comprueba firma, expiración y emisor del JWT, y crea el `traceId`. Roles y dueño del dato los decide cada servicio, que vuelve a validar el token. |
| Consecuencias positivas | El cliente usa una sola dirección. Una petición sin token válido no llega a los servicios. Agregar una réplica no exige cambiar configuración. |
| Consecuencias negativas | Dos procesos más. El Gateway es un punto único de falla mientras tenga una sola instancia. El registro tarda unos segundos en reflejar una caída: por eso el Gateway traduce esos fallos a 503 o 504. |
| Revisión | En Kubernetes, su DNS y sus Services reemplazan a Eureka. |

---

## ADR-0017 — Configuración compartida con Spring Cloud Config

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Con varios servicios, un mismo valor se repite en varios archivos, y cambiar una política del banco (el límite de retiro) obligaba a volver a desplegar. |
| Alternativas | (a) Un archivo por servicio y variables de entorno. (b) Config Server con un repositorio Git. (c) Config Server con una carpeta (`native`). |
| Decisión | (c) con `config-repo/`, versionada junto al código. La importación es opcional: cada servicio conserva valores por defecto y arranca aunque Config Server no responda. `POST /actuator/refresh` vuelve a leer la configuración sin reiniciar. Los secretos siguen en variables de entorno. |
| Consecuencias positivas | Un solo lugar para lo compartido y cambios con historial en Git. |
| Consecuencias negativas | Un proceso más; con dos réplicas hay que refrescar cada una. Solo cambian en caliente las propiedades enlazadas con `@ConfigurationProperties` y setters. |
| Revisión | Si `config-repo` se mueve a otro repositorio, pasar a (b); si hay muchas réplicas, evaluar Spring Cloud Bus. |

---

## ADR-0018 — Eventos entre servicios con RabbitMQ

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Los eventos de Spring solo llegan dentro del mismo proceso. Al separar `notifications`, `customers` y `accounts`, el reporte, la bitácora y las notificaciones los necesitan desde otro. |
| Alternativas | (a) Llamar por HTTP a cada interesado. (b) RabbitMQ. (c) Kafka. |
| Decisión | (b): un exchange `banking.events` de tipo `topic` y una cola durable por consumidor. Todo mensaje viaja en `EventEnvelope`: id, tipo, versión, fecha, actor, `correlationId` y contenido. No se usa DLQ: agotados los reintentos, el mensaje se descarta y queda el error en el log. |
| Consecuencias positivas | Quien publica no conoce a quien escucha; un consumidor detenido recibe sus mensajes al volver. |
| Consecuencias negativas | Consistencia eventual y entrega "al menos una vez": puede haber duplicados. Un mensaje que siempre falla se pierde, salvo el registro en el log. |
| Revisión | Si perder un mensaje fallido no es aceptable, agregar una DLQ; si hace falta volver a leer eventos pasados, evaluar Kafka. |

---

## ADR-0019 — Una base de datos por servicio

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Un servicio que lee las tablas de otro no es independiente: cualquier cambio de esquema los rompe a los dos. |
| Alternativas | (a) Una base compartida. (b) Un esquema por servicio. (c) Una base y un usuario por servicio. (d) Un servidor por servicio. |
| Decisión | (c), en el mismo contenedor de PostgreSQL. Cada usuario solo puede conectarse a su base. Las tablas anteriores de `banking` se conservan sin uso; eliminarlas será una migración posterior. |
| Consecuencias positivas | Cada servicio evoluciona su esquema; el aislamiento lo garantizan los permisos y no la disciplina. |
| Consecuencias negativas | No hay llaves foráneas ni transacciones entre servicios. El autorregistro puede dejar un cliente sin usuario si falla la segunda escritura. |
| Revisión | Si la carga de un servicio afecta a los demás, moverlo a su propio servidor. |

---

## ADR-0020 — Llamadas entre servicios con un token propio

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | `accounts-service` pregunta por un cliente sin que la operación sea de una persona en particular; el Gateway no puede ser la única protección. |
| Alternativas | (a) Confiar en la red interna. (b) Reenviar el token del usuario. (c) Un token propio de cada servicio. (d) Un servidor de autorización con `client_credentials`. |
| Decisión | (c): JWT HS256 firmado con `SERVICE_JWT_SECRET`, válido un minuto, con `aud` igual al servicio llamado y rol `SERVICE`. Solo abre `/internal/**`, y esas rutas no aceptan tokens de usuario. |
| Consecuencias positivas | Un token de usuario no abre rutas internas ni al revés, y un token interceptado sirve poco tiempo y para un solo destino. |
| Consecuencias negativas | La clave es compartida: quien la tenga puede emitir tokens a nombre de cualquier servicio. |
| Revisión | En producción, pasar a (d) con claves asimétricas. |

---

## ADR-0021 — Resiliencia en las llamadas HTTP con Resilience4j

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Un servicio lento o caído retiene los hilos de quien lo llama y extiende el fallo. |
| Alternativas | (a) Solo tiempos límite. (b) Resilience4j con anotaciones. (c) El Circuit Breaker de Spring Cloud sobre los clientes `@HttpExchange`. |
| Decisión | (b): 1 s para conectar y 2 s para leer, hasta 3 intentos solo en consultas y un circuito por servicio. El perfil del cliente responde sin cuentas y lo indica con `accountsAvailable: false`; abrir una cuenta falla con 503, porque no se puede suponer que el cliente existe. |
| Consecuencias positivas | Con el circuito abierto se responde de inmediato y el servicio caído no recibe más carga. |
| Consecuencias negativas | La primera consulta con el servicio caído puede tardar varios segundos por los reintentos. La ventana de 6 llamadas es de demostración. |
| Revisión | Ajustar ventana y umbral con tráfico real. |

---

## ADR-0022 — Outbox y consumidor idempotente

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Publicar en RabbitMQ después del commit perdía el evento si el broker no respondía o el proceso caía en ese instante. RabbitMQ, además, puede entregar dos veces el mismo mensaje. |
| Alternativas | (a) Publicar antes del commit. (b) Transacción distribuida entre PostgreSQL y RabbitMQ. (c) Outbox con un proceso que consulta la tabla. (d) Outbox con captura de cambios (Debezium). |
| Decisión | (c) en todo servicio que publica eventos: el evento se guarda en `outbox_events` con el cambio, y `OutboxRelay` lo envía cada segundo y lo marca cuando el broker confirma. Los consumidores anotan cada evento en `processed_events`, en la misma transacción que su efecto. |
| Consecuencias positivas | Con RabbitMQ caído las operaciones siguen y los eventos salen cuando vuelve. Un mensaje repetido no repite el efecto. |
| Consecuencias negativas | Hasta un segundo de retraso y una consulta por segundo. Las dos tablas crecen: falta un proceso que borre lo antiguo. RabbitMQ descarta un evento que ninguna cola espera: cada consumidor debe haber arrancado al menos una vez antes de publicar. |
| Revisión | Si el retraso o la carga de la consulta importan, pasar a (d). |

---

## ADR-0023 — Transferencias a otro banco como SAGA por coreografía

**Fecha:** 2026-12-25

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Una transferencia a otro banco cambia datos en `accounts-service` y en un sistema ajeno. No hay una transacción que cubra a los dos, y el otro banco puede rechazar o no contestar. |
| Alternativas | (a) Llamada HTTP dentro de la transacción. (b) SAGA por orquestación. (c) SAGA por coreografía. |
| Decisión | (c): `accounts-service` retiene los fondos y publica `FundsHeld`; `interbank-service` envía la orden y publica `TransferAccepted` o `TransferRejected`; `accounts-service` descuenta o libera. El estado queda en `interbank_transfers` y se consulta en `GET /api/v1/interbank-transfers/{id}`. Sin respuesta a tiempo pasa a `UNDER_REVIEW` y los fondos siguen retenidos. |
| Consecuencias positivas | Cada paso es una transacción local y se puede repetir. El saldo retenido no se usa dos veces. Reutiliza el Outbox y el consumidor idempotente. |
| Consecuencias negativas | El flujo completo no se ve en un solo lugar; hay que seguir el `traceId`. Una transferencia en revisión necesita a una persona: todavía no hay una operación para resolverla, salvo que llegue la respuesta tardía. El reporte diario y los correos todavía no incluyen estas transferencias. |
| Revisión | Con más de tres participantes o ramas, pasar a (b). |

---

## ADR-0024 — Cola de mensajes fallidos por consumidor

**Fecha:** 2026-12-29

| Campo | Contenido |
|---|---|
| Estado | Propuesto. |
| Contexto | Un mensaje que agotaba los reintentos se descartaba. Solo quedaba el error en el log, y el evento no se podía recuperar. |
| Alternativas | (a) Descartar. (b) Devolverlo a la cola: se repite sin fin y retiene a los demás. (c) Una cola de fallidos para todo el banco. (d) Una cola de fallidos por consumidor. (e) Configurarla con una *policy* del broker, fuera del código. |
| Decisión | (d): cada cola tiene su `<cola>.dlq`, declarada en `MessagingConfiguration.subscription`. RabbitMQ mueve ahí el mensaje rechazado, con el motivo en la cabecera `x-death`. |
| Consecuencias positivas | El evento no se pierde y se sabe qué consumidor falló. Corregida la causa, se reenvía solo a esa cola, sin repetirlo a los demás; el consumidor idempotente evita el doble efecto. |
| Consecuencias negativas | La revisión y el reenvío son manuales, y nadie avisa si la cola crece. RabbitMQ no permite cambiar los argumentos de una cola existente: las creadas antes de este cambio se deben borrar una vez. |
| Revisión | Al operar en producción, agregar una alerta por tamaño de la cola; si cambian los argumentos con frecuencia, pasar a (e). |

---

## Decisiones que no requieren un ADR

No toda decisión es arquitectónica. Estas se tomaron en el código, pero se documentan mejor en el propio código o en la guía, porque su impacto es local y fácil de revertir:

- `BigDecimal` con escala 2 para el saldo (corrección de montos).
- `EnumType.STRING` para el tipo de cuenta.
- Orden por `id` en los listados.
- Constructor sin argumentos `protected` en las entidades.
- Nombres de paquetes y de los recursos en las rutas (`/api/v1/customers`).

**Pregunta para el laboratorio:** ¿con qué criterio decidimos si algo merece un ADR? Respuesta orientadora: si es costoso de revertir, afecta a varias partes del sistema o a quienes consumen la API, o si alguien preguntará después «¿por qué se hizo así?».

## Referencias

**Oficiales**

- Nygard, M. *Documenting Architecture Decisions* (2011): https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions
- IETF. RFC 9457, *Problem Details for HTTP APIs*: https://www.rfc-editor.org/rfc/rfc9457
- Spring Data JPA Reference: https://docs.spring.io/spring-data/jpa/reference/
- Spring Framework — Exceptions en Web MVC: https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html
- Spring Framework — API Versioning: https://docs.spring.io/spring-framework/reference/web/webmvc-versioning.html
- OWASP. *File Upload Cheat Sheet*: https://cheatsheetseries.owasp.org/cheatsheets/File_Upload_Cheat_Sheet.html
- AWS SDK for Java 2.x: https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/home.html
- RustFS: https://github.com/rustfs/rustfs
- OpenPDF: https://github.com/LibrePDF/OpenPDF

**Propuesta didáctica**

- ADR-0001 proviene de `clases/2026-12-03/2026-12-03-02-teoria-arquitectura-y-principios.md` (sección 4).
- ADR-0002 a ADR-0007 son una propuesta elaborada a partir del código de `banking-api-pre-developed` y de las pruebas realizadas el 3 de diciembre de 2026.
