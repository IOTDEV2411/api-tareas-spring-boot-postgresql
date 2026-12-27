# ADR 0002 — PostgreSQL 18 en desarrollo, H2 en los tests y Flyway para el esquema

- **Estado:** aceptada
- **Fecha:** 2026-12-27

## Contexto

El enunciado propone H2 en memoria, que pierde los datos al reiniciar. PostgreSQL 18 está instalado en el equipo. El
runner de GitLab no tiene Docker, así que en la CI no hay PostgreSQL ni Testcontainers.

## Decisión

- **PostgreSQL 18** (`127.0.0.1:5433`, base `tasks_db`) para desarrollo y demo.
- **H2 en memoria** con `MODE=PostgreSQL` para los tests, en scope `test`: no se incluye en el JAR.
- **Flyway** crea el esquema con una única migración para ambos motores. Hibernate usa `ddl-auto=validate`.

| Alternativa | Por qué se descarta |
|---|---|
| Solo H2 | Los datos no sobreviven a un reinicio |
| Testcontainers | Exige Docker, y el runner no lo tiene |
| `ddl-auto=update` | Sin historial, y no gestiona renombrados ni borrados |

## Consecuencias

- Los tests corren en cualquier equipo sin instalar una base de datos ni crear `.env`.
- Si la entidad y la migración no coinciden, la aplicación no arranca.
- **H2 no es PostgreSQL:** que pasen los tests no garantiza el comportamiento en PostgreSQL. Por eso la verificación manual
  del README es necesaria.
- Flyway avisa de que H2 2.5.252 es posterior a la última versión que ha verificado (2.3.232). Es un aviso: la migración se
  aplica y los tests pasan. No se fija una versión antigua de H2 para no apartarse del BOM de Spring Boot.
