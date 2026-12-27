# ADR 0003 — Contrato OpenAPI generado con `springdoc-openapi`

- **Estado:** aceptada
- **Fecha:** 2026-12-27

## Contexto

La API necesita una documentación que se pueda explorar y que no se desvíe del código. En la TAREA_03 el contrato se
escribió a mano en `openapi.yaml` y se comprobaba con tests.

## Decisión

Generar el contrato desde el código con `springdoc-openapi-starter-webmvc-ui` 3.3.1, construido sobre Spring Boot 4.2.0.
Spring Initializr propone la 3.2.1, también válida para 4.2; se eligió la más reciente de la rama compatible.

- Contrato en `/v3/api-docs` y Swagger UI en `/swagger-ui/index.html`.
- `OpenApiIntegrationTest` comprueba rutas, métodos, códigos de respuesta y esquemas.

## Consecuencias

- Rutas, tipos y restricciones (`@NotBlank`, `@Size`) salen del código, sin duplicarlos.
- Los códigos de error se declaran a mano con `@ApiResponse`, lo que alarga el controller. Los tests detectan si falta uno.
- El contrato solo existe con la aplicación en marcha: no hay un `openapi.yaml` versionado.
- Springdoc avisa al arrancar de que ambas rutas están activas. En esta entrega es intencionado; en un despliegue público
  habría que decidir si se desactivan.
- Swagger UI se abre en `127.0.0.1`, no en `localhost`: la API solo escucha en IPv4.
