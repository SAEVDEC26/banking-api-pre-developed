# Contratos OpenAPI

Un archivo por servicio, generado por springdoc con el sistema en ejecución. No se editan a mano.

Para actualizarlos, abrir `http://127.0.0.1:<puerto>/v3/api-docs` de cada servicio (8081 a 8084, ejecutados desde el
IDE) y guardar la respuesta; `servers` apunta al Gateway. Swagger UI: `/swagger-ui.html` en el mismo puerto.

- `/internal/**` no aparece: solo lo usan otros servicios (ADR-0020).
- `interbank-service` no tiene API: solo consume y publica eventos.
- El contrato anterior del monolito (`docs/openapi.yaml`) está en el historial de Git, hasta `ms-19`.
