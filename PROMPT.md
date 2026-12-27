# PROMPT — API de Tareas (Spring Boot 4 + PostgreSQL + OpenAPI)

Construye una API REST pura en capas (`Controller → Service → Repository → Entity`)
para gestionar tareas usando Spring Boot 4.x sobre Java 25 LTS, Spring Data JPA,
PostgreSQL 18 (desarrollo/demo) y H2 (perfil `test` para CI), Maven Wrapper (`mvnw`),
OpenAPI 3 (`springdoc-openapi` 3.x), JUnit 5 y MockMvc, cumpliendo íntegramente
`README.md` y la rúbrica `microproyecto-software-v1` (v1.1) de `..\..\CLAUDE.md`.

## Requisitos clave
- Sin Lombok: getters/setters explícitos en la entidad `Task` y DTOs `record` de Java.
- 7 endpoints exactos del `README.md` bajo `/api/tasks`, más `/actuator/health`,
  `/v3/api-docs` y `/swagger-ui/index.html` (abriendo siempre en `127.0.0.1:8080`).
- Validación declarativa en `TaskRequest` (no exponer la entidad JPA) y manejo global
  de errores con `@RestControllerAdvice` (`400`, `404`, `500` sin stack trace).
- Persistencia real en PostgreSQL 18 (`127.0.0.1:5433`, base `tasks_db`) con
  credenciales exclusivamente por variables de entorno (`.env.example` versionado,
  `.env` ignorado). Perfil `test` con H2 para el runner shell sin Docker (`cloudrun`).
- Higiene Git NTFS ↔ Linux (`.gitattributes` + `git update-index --chmod=+x mvnw`).
- Calidad y CI: Checkstyle o Spotless, cobertura JaCoCo 0.8.16 y `.gitlab-ci.yml`
  con `tags: [cloudrun]`, caché `.m2/repository` y diagnóstico de JDK en el runner.
- Documentación: `AGENTS.md`, `docs/adr/`, `docs/uso-de-ia.md`, `docs/benchmarks.md`
  y `README.md` con Mermaid (incluyendo errores), badges y `cc:que-se-valora` intacto.

## Restricciones
- No usar skills de terceros (`skills.sh`).
- No usar Testcontainers en CI (ejecutor shell sin Docker) ni `localhost` en URLs JDBC.
- No incluir `Pageable` ni Spring Security ni despliegue público en esta entrega.
- No ejecutar `git commit` ni `git push` sin autorización explícita.