# Banking API — reglas para agentes de código

Proyecto didáctico: sistema bancario en Java 25, Spring Boot 4.2, Spring Cloud 2026.0, PostgreSQL y RabbitMQ
(Docker Compose). Servicios de negocio: `customers-service` (8082), `accounts-service` (8083),
`notifications-service` (8084), `interbank-service` (8085) y `banking-api` (8081: identidad, reportes, bitácora y
perfil). Infraestructura: `gateway` (8080), `discovery-server` (8761) y `config-server` (8888).
Cada aplicación vive en su carpeta con su propio `pom.xml` y su Maven Wrapper; los comandos se ejecutan dentro
de esa carpeta. `compose.yaml`, `docs/`, `http/` y `.env` son comunes y están en la raíz.
El esquema lo crean las migraciones de Flyway (`src/main/resources/db/migration`); las pruebas usan H2 en
modo PostgreSQL con las mismas migraciones.
Paquete raíz: `gt.edu.cunoc.banking`. Pruebas unitarias (`*Test`, sin Spring ni Docker): `.\mvnw.cmd test`;
todas, incluidas las de integración (`*IT`, con Spring, MockMvc y Testcontainers): `.\mvnw.cmd verify`.
`verify` también combina la cobertura de las dos fases (JaCoCo) en `target/site/jacoco-merged/index.html` y
falla si las líneas cubiertas de `domain` y `usecases/*/core` bajan de 50 % (`jacoco.line.minimum`).

## Objetivo de la refactorización
Combinar Vertical Slice Architecture, puertos y adaptadores (hexagonal), la regla de dependencias de
Clean Architecture y REPR, con decisiones pragmáticas. Segunda etapa: validación completa de la
entrada, un formato de error estándar (Problem Details, RFC 9457) y el contrato OpenAPI al día. Tercera
etapa: PostgreSQL, migraciones versionadas, casos de uso transaccionales y consultas parametrizadas.
Cuarta etapa: límites de módulos verificables, DDD táctico en `accounts` y notificaciones después del commit.
Quinta etapa: microservicios, eventos con RabbitMQ y una SAGA.

## Reglas
1. Un slice por caso de uso: `<modulo>/usecases/<caso>/http` (un solo archivo, `<Caso>Endpoint`, con el
   Request, el Response y el WebMapper declarados como tipos internos privados) y
   `<modulo>/usecases/<caso>/core` (Command o Query, UseCase, Result y los puertos de salida que solo usa
   ese caso de uso).
2. Lo compartido de un módulo vive en `<modulo>/domain`, `<modulo>/core` (puertos de salida que usan varios
   casos de uso en `port/out`; contrato para otros módulos en `moduleapi`, incluidos los eventos y las
   excepciones que otros módulos usan; suscriptores y eventos internos en `event`; excepciones internas en
   `exception`; modelos de lectura en `readmodel`) y
   `<modulo>/infrastructure` (`persistence`, `notification`, `storage`: un subpaquete por responsabilidad).
3. El dominio (`domain`) es Java puro: sin Spring, sin Jakarta Persistence, sin Jakarta Validation.
4. Los casos de uso (`<Caso>UseCase`) no reciben Requests ni devuelven Responses HTTP, ni usan entidades JPA, `ResponseEntity`,
   `MultipartFile` o `HttpStatus`. Reciben un Command o Query y devuelven un Result o un modelo de lectura.
5. Decisión pragmática: los casos de uso pueden usar `@Service` y `@Transactional`. Solo `GetCustomerUseCase`
   (en `customers-service`) no tiene anotaciones y se registra con `@Bean` en `configuration/CustomersConfiguration`.
6. El dominio está separado de la entidad JPA: `<Entidad>JpaEntity` y su mapper viven en
   `infrastructure/persistence`; el adaptador implementa los puertos de salida.
7. Un slice no llama a otro slice. Entre módulos solo se importa `<otro-modulo>.core.moduleapi`
   (`identity` → `customers`). Si el otro módulo está en otro servicio, su `moduleapi` local declara lo que se
   necesita de él y lo implementa un adaptador HTTP (regla 33). Nadie depende de `reports` ni `audit`.
   El contrato que un módulo publica para otros módulos vive en `<modulo>/core/moduleapi`; `port/out`
   es solo para lo que el módulo necesita de afuera (base de datos, correo, almacenamiento).
   Una consulta que une datos de varios módulos es una composición en `composition/<consulta>`
   (Query, Composition, Result y Endpoint): solo usa los paquetes `core/moduleapi` de los módulos y
   ningún módulo depende de ella. No es un módulo; si crecen, pueden volverse un módulo de reportería.
8. Los Endpoints solo traducen HTTP (ruta, código de estado, cabeceras). La validación de forma se
   declara en el Request con Jakarta Bean Validation, un mensaje por restricción, y se activa con
   `@Valid`; las reglas de negocio viven en el UseCase o en el dominio.
9. Los errores se traducen en un único manejador global, `shared/errors/GlobalExceptionHandler`
   (`@RestControllerAdvice`), con `ProblemDetail`. Las excepciones de aplicación no conocen HTTP: heredan
   de `NotFoundException`, `ConflictException` o `InvalidInputException` (`shared/errors`), y el
   manejador traduce tipo → código. Los Endpoints no tienen `@ExceptionHandler` locales. Un error esperado
   (4xx) se registra en `WARN`, sin traza y con el tipo de la excepción, no su mensaje (puede llevar datos
   personales); uno inesperado, en `ERROR` con la traza.
10. Se conservan rutas, códigos HTTP y JSON de éxito, salvo en el paso que pida cambiarlos. El formato de los errores, `docs/openapi/` y
    las aserciones de las pruebas de integración cambian solo en el paso que lo pida.
11. DDD táctico solo donde el paso lo pida (hoy: el *value object* `Money` y el agregado `Account`: las
    invariantes viven en la raíz, que expone operaciones y no *setters*). Sin Mediator, sin módulos Maven,
    sin requisitos funcionales nuevos y sin dependencias nuevas salvo las que el paso pida.
12. Los contratos que son interfaces llevan el prefijo `I` (`ICustomerRepository`, `IEmailSender`,
    `ICustomerLookup`). Los repositorios de Spring Data (`<Entidad>JpaRepository`) no lo llevan: son
    detalle del adaptador.
13. Los listados se paginan: parámetros de consulta `page` (desde 0), `size` (con valor por defecto y
    tope) y `sort` (solo campos permitidos, desempate por `id`), declarados y validados en un Request.
    La respuesta es `{ "content": [...], "page": { size, number, totalElements, totalPages } }`.
    `Pageable` y `Page` de Spring Data se quedan en el adaptador; el UseCase recibe una Query y
    devuelve un modelo de lectura de página.
14. El esquema cambia solo con una migración nueva `V<n>__<descripcion>.sql`; nunca se edita una migración
    ya aplicada. `spring.jpa.hibernate.ddl-auto=validate`. El SQL de las migraciones debe funcionar en
    PostgreSQL y en H2 en modo PostgreSQL.
15. El límite transaccional es el método `execute` del UseCase que escribe (`@Transactional`); los
    adaptadores no deciden la transacción de un caso de uso. Si el caso de uso llama a un servicio externo
    (HTTP), la llamada va antes y fuera de la transacción, y la escritura se delimita con
    `TransactionOperations` (ejemplo: `TransferUseCase`).
16. Las consultas de lectura con SQL propio usan `JdbcClient` en un adaptador de `infrastructure/persistence`,
    con parámetros con nombre; nunca se concatenan valores en el SQL.
17. Las credenciales no se versionan: llegan por variables de entorno o por `.env` (ignorado por Git);
    `.env.example` documenta las variables con valores ficticios.
18. Visibilidad mínima: una clase es pública solo si otro paquete la usa. Los Endpoints, las entidades
    JPA, los repositorios de Spring Data y los adaptadores son *package-private*. Cada
    límite tiene un `package-info.java` que dice qué contiene y quién puede depender de él.
19. Sin condicionales anidados (`if/else` profundos): usar *guard clauses* con retornos o excepciones
    tempranas.
20. Cada módulo es dueño de sus tablas: la persistencia de un módulo no usa entidades JPA ni repositorios
    de otro módulo; otro agregado se referencia por su id (`Long customerId`), no con `@ManyToOne`.
21. Un módulo reacciona a lo que pasa en otro con eventos publicados en su `core/moduleapi` y escuchados con
    `@TransactionalEventListener` (después del commit); si el suscriptor escribe en la base, usa
    `@Transactional(propagation = REQUIRES_NEW)`. Un fallo del suscriptor no revierte la operación original.

22. Las reglas de límites (dominio puro, núcleo del caso de uso sin HTTP ni adaptadores, slices
    independientes, acceso entre módulos solo por `core/moduleapi`, módulos sin ciclos, núcleo de `shared`
    sin módulos y prefijo `I` en los contratos) se comprueban en `ArchitectureTest` (ArchUnit). Si una
    regla cambia, cambian juntas la regla escrita aquí y la prueba.

23. Las rutas de negocio llevan la versión en el segmento de ruta: `@GetMapping(path = "/api/v{version}/...",
    version = "1")`. Las versiones soportadas se declaran en `shared/ApiVersioningConfig`; Actuator y la
    documentación OpenAPI no llevan versión.

24. Un recurso con varias representaciones (JSON y PDF) usa la misma ruta y negocia con `Accept`
    (`produces`); el caso de uso no cambia y el renderizador vive en la capa `http` del slice.

25. Un adaptador HTTP de salida (`infrastructure/<proveedor>`) usa `RestClient` con tiempos máximos de
    conexión y lectura en propiedades, y traduce toda falla técnica a una excepción de aplicación que
    hereda de `ExternalServiceUnavailableException` (503). Se prueba contra WireMock, no contra el servicio real.

26. Los archivos (fotografías) se guardan en un almacenamiento compatible con S3 mediante `IPhotoStorage`;
    nunca en el disco del contenedor ni con una URL pública. La descarga pasa por la API con las mismas
    reglas de acceso que el recurso dueño.

27. Quien cambia una cuenta la lee con `findByIdForUpdate`, dentro de la transacción; con dos cuentas, primero
    la de menor id. Toda operación de dinero nueva que el cliente pueda reintentar recibe `Idempotency-Key`.

28. Todo evento de un `core/moduleapi` implementa `shared/events/DomainEvent`: así queda en la bitácora. Los
    módulos `reports` y `audit` solo escuchan eventos; no consultan tablas ni contratos de otros módulos.

29. El Gateway autentica y enruta por nombre lógico (`lb://<servicio>`); no contiene reglas de negocio ni de
    autorización. Solo publica `/api/**`: `/internal/**`, Actuator y la documentación quedan dentro de la red.

30. La configuración compartida vive en `config-repo/` y la entrega Config Server; nunca contiene secretos. Cada
    aplicación conserva valores por defecto y debe poder arrancar sin Config Server.

31. Toda petición lleva `X-Trace-Id`: lo crea el Gateway y cada servicio lo escribe en sus logs y lo propaga.

32. Cada servicio tiene su base y su usuario (`docker/postgres/create-databases.sh`): ninguno lee tablas de otro.
    Lo que necesita lo pide por HTTP o lo recibe por eventos.

33. Llamar a otro servicio: contrato en `<módulo>/core/moduleapi` e implementación en
    `<módulo>/infrastructure/http` (`@HttpExchange` + adaptador). El servicio llamado publica `/internal/v1/**`,
    que solo acepta tokens de servicio. La llamada va fuera de la transacción.

34. Toda llamada entre servicios tiene tiempo límite y `@CircuitBreaker`; `@Retry` solo en consultas. Una respuesta
    parcial se declara en el contrato (`accountsAvailable`), nunca se disfraza de dato completo.

35. Los eventos entre servicios viajan en `EventEnvelope` por el exchange `banking.events`; cada consumidor tiene
    su cola y la recibe por `IncomingEvents.handle`. No se comparte una librería: cada servicio tiene su copia.

36. El evento se guarda en `outbox_events` dentro de la transacción del caso de uso; nadie llama a RabbitMQ desde un
    caso de uso. Todo consumidor pasa por `IncomingEvents.handle`, que descarta duplicados y es una transacción:
    dentro no se hacen llamadas HTTP ni se envían correos. Un mensaje que agota los reintentos pasa a `<cola>.dlq`;
    toda cola de consumo se declara con `MessagingConfiguration.subscription`, que crea las dos.

37. Una operación que cambia datos de varios servicios es una SAGA: su estado se guarda en cada paso, cada
    transición se puede repetir sin efecto doble y solo se compensa con una respuesta definitiva. Sin respuesta,
    pasa a revisión. Los fallos simulados se configuran únicamente en el perfil `demo`.

## Forma de trabajo
- Hacer solo el paso pedido; si algo queda fuera, mencionarlo al final en lugar de hacerlo.
- Al terminar: ejecutar las pruebas, listar los archivos creados, modificados y eliminados, e indicar
  cualquier desviación de estas reglas.
- No hacer commits: los hace la persona.
