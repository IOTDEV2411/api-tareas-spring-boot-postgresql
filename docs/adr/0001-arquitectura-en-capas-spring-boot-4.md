# ADR 0001 — Arquitectura en capas con Spring Boot 4, sin Lombok y con DTOs `record`

- **Estado:** aceptada
- **Fecha:** 2026-12-27

## Contexto

El enunciado pide Controller → Service → Repository → Entity con Spring Boot 3.2, Java 21 y Lombok. En diciembre de 2026,
Spring Boot 3.2 y 3.5 ya no tienen soporte OSS y el de 4.0 termina el 2026-12-31. En el equipo solo hay un JDK LTS: el 25.

## Decisión

- **Spring Boot 4.2.1 sobre Java 25.** Es la versión por defecto de Spring Initializr, con soporte OSS hasta el 2027-12-31.
- **Dependencias en un solo sentido:** el controller solo conoce el service; el service, el repository. La entidad `Task`
  no llega al controller.
- **DTOs `record`:** `TaskRequest` solo declara los campos que el cliente puede enviar. `id`, `createdAt` y `updatedAt` no
  se pueden asignar desde fuera (*mass assignment*).
- **Sin Lombok:** getters, setters y constructores explícitos en la única entidad. Checkstyle rechaza los imports de Lombok.
- **`PUT` es un reemplazo completo:** los campos ausentes vuelven a su valor por defecto.
- **Errores como `{ "error": "..." }`** en lugar de `ProblemDetail` (RFC 9457).

## Consecuencias

- La validación está en `TaskRequest`, no en la entidad como sugiere el enunciado.
- La entidad es más larga, pero no depende de un procesador de anotaciones ligado a la versión del JDK.
- Quien use `PUT` para cambiar un solo campo pierde los demás. Está documentado en OpenAPI; una edición parcial
  correspondería a `PATCH`.
- El formato de error es sencillo, a costa de no seguir el estándar RFC 9457.
- El runner de GitLab no trae Java: el pipeline instala un JDK 25 fijado en `scripts/ci-jdk.sh`.
- El código evita la sintaxis posterior a Java 21, así que también compila para esa versión.
