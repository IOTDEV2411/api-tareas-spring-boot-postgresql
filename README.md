# ☕ API de Tareas — Spring Boot

[![pipeline](https://gitlab.codecrypto.academy/simeonvega24/1.3.10-sprint-boot-tareas/badges/main/pipeline.svg)](https://gitlab.codecrypto.academy/simeonvega24/1.3.10-sprint-boot-tareas/-/pipelines)
[![coverage](https://gitlab.codecrypto.academy/simeonvega24/1.3.10-sprint-boot-tareas/badges/main/coverage.svg)](https://gitlab.codecrypto.academy/simeonvega24/1.3.10-sprint-boot-tareas/-/pipelines)

## 🎯 Objetivo del proyecto

Construir el mismo CRUD de tareas que en los proyectos Node.js, pero con el **stack Java empresarial**: Spring Boot, JPA y una base de datos SQL. El objetivo es comparar ecosistemas y entender la **arquitectura en capas** que domina el desarrollo backend en Java.

Con este proyecto el alumno aprende:

- La arquitectura **Controller → Service → Repository → Entity**.
- Cómo **Spring Data JPA** genera las consultas SQL a partir de interfaces.
- El uso de **H2**, una base de datos SQL en memoria ideal para los tests, junto a **PostgreSQL** para los datos reales.
- Tests de integración con **JUnit** y MockMvc.
- Cómo describir la API con **OpenAPI** y comprobar ese contrato con tests.

## 🚀 Instalación y ejecución

Requisitos: **JDK 25** y **PostgreSQL 18** en `127.0.0.1:5433`. Maven no hace falta: lo descarga el wrapper.

**1. Crear el usuario y la base de datos** (una sola vez; pide la contraseña nueva y la del administrador `postgres`):

```powershell
& "C:\Program Files\PostgreSQL\18\bin\createuser.exe" -h 127.0.0.1 -p 5433 -U postgres --pwprompt tasks_app
& "C:\Program Files\PostgreSQL\18\bin\createdb.exe" -h 127.0.0.1 -p 5433 -U postgres -O tasks_app tasks_db
```

**2. Configurar las credenciales:** copiar la plantilla y rellenar `DB_USERNAME` y `DB_PASSWORD` en `.env`.

```powershell
Copy-Item .env.example .env
```

**3. Compilar, probar y arrancar:**

```powershell
.\mvnw.cmd clean verify       # Linux/macOS: ./mvnw clean verify
.\mvnw.cmd spring-boot:run    # Linux/macOS: ./mvnw spring-boot:run
```

La API queda en <http://127.0.0.1:8080> y su documentación interactiva en <http://127.0.0.1:8080/swagger-ui/index.html>. Al arrancar, Flyway crea la tabla `tasks`.

| Variable | Ejemplo | Uso |
|---|---|---|
| `SERVER_ADDRESS` | `127.0.0.1` | Interfaz en la que escucha: por defecto, solo este equipo |
| `SERVER_PORT` | `8080` | Puerto de la API |
| `DB_URL` | `jdbc:postgresql://127.0.0.1:5433/tasks_db` | Base de datos (`127.0.0.1`, no `localhost`: escucha solo en IPv4) |
| `DB_USERNAME` | `tasks_app` | Usuario de PostgreSQL |
| `DB_PASSWORD` | — | Contraseña; en `.env`, sin comillas y con `\` escrita como `\\` |

Si el arranque falla con `'url' must start with "jdbc"`, falta el fichero `.env` o se ha lanzado desde otra carpeta.

## ⚙️ Funcionalidades (endpoints)

| Método | Ruta | Acción | Éxito | Errores |
|--------|------|--------|-------|---------|
| GET | `/api/tasks` | Listar todas las tareas, primero las más recientes | 200 | — |
| GET | `/api/tasks/{id}` | Obtener tarea por ID | 200 | 400, 404 |
| POST | `/api/tasks` | Crear tarea | 201 + `Location` | 400, 415 |
| PUT | `/api/tasks/{id}` | Reemplazar tarea | 200 | 400, 404, 415 |
| DELETE | `/api/tasks/{id}` | Eliminar tarea | 204 | 400, 404 |
| GET | `/api/tasks/completed/{completed}` | Filtrar por estado | 200 | 400 |
| GET | `/api/tasks/search?title=palabra` | Buscar por título (case-insensitive) | 200 | 400 |

Además: `/v3/api-docs` (contrato OpenAPI), `/swagger-ui/index.html` y `/actuator/health`.

Modelo `Task`: `id`, `title` (obligatorio, hasta 255 caracteres), `description` (hasta 2000, por defecto `""`), `completed` (por defecto `false`), `createdAt` y `updatedAt`.

- **`PUT` reemplaza la tarea completa:** `title` es obligatorio y, si faltan `description` o `completed`, vuelven a su valor por defecto.
- **Los errores siempre tienen la misma forma:** `{ "error": "mensaje" }`. Un fallo inesperado responde 500 con un mensaje genérico; el detalle solo va al log.

### Ejemplo de uso

En PowerShell 7:

```powershell
curl.exe -i -X POST http://127.0.0.1:8080/api/tasks -H "Content-Type: application/json" -d '{"title": "Aprender Spring Boot", "description": "Capas y JPA"}'
```

```text
HTTP/1.1 201
Location: http://127.0.0.1:8080/api/tasks/1
Content-Type: application/json

{"id":1,"title":"Aprender Spring Boot","description":"Capas y JPA","completed":false,"createdAt":"2026-12-27T15:42:26.074492Z","updatedAt":"2026-12-27T15:42:26.074492Z"}
```

### Probar los endpoints con curl

Con la API en marcha, en PowerShell 7 y en este orden. Si la tarea creada no tiene el `id` 1, hay que cambiarlo en las URL.

```powershell
# 1. Crear: 201 y cabecera Location
curl.exe -i -X POST http://127.0.0.1:8080/api/tasks -H "Content-Type: application/json" -d '{"title": "Aprender Spring Boot", "description": "Capas y JPA"}'

# 2. Listar todas: 200
curl.exe -i http://127.0.0.1:8080/api/tasks

# 3. Obtener por ID: 200
curl.exe -i http://127.0.0.1:8080/api/tasks/1

# 4. Reemplazar: 200, con updatedAt renovado y createdAt sin cambios
curl.exe -i -X PUT http://127.0.0.1:8080/api/tasks/1 -H "Content-Type: application/json" -d '{"title": "Aprender Spring Boot 4", "description": "Capas y JPA", "completed": true}'

# 5. Filtrar por estado: 200
curl.exe -i http://127.0.0.1:8080/api/tasks/completed/true

# 6. Buscar por título, sin distinguir mayúsculas: 200
curl.exe -i "http://127.0.0.1:8080/api/tasks/search?title=spring"

# 7. Eliminar: 204, sin cuerpo
curl.exe -i -X DELETE http://127.0.0.1:8080/api/tasks/1
```

Casos de error:

```powershell
# 400: {"error":"title es obligatorio y no puede estar en blanco"}
curl.exe -i -X POST http://127.0.0.1:8080/api/tasks -H "Content-Type: application/json" -d '{"title": " "}'

# 404: {"error":"No existe la tarea con id 999999"}
curl.exe -i http://127.0.0.1:8080/api/tasks/999999
```

## 🏗️ Arquitectura

```mermaid
flowchart LR
    client([Cliente HTTP]) --> controller
    swagger([Swagger UI]) -->|/v3/api-docs| springdoc[springdoc-openapi]
    springdoc -.->|lee rutas y DTOs| controller

    subgraph api[API Spring Boot]
        controller[TaskController<br/>HTTP y validación] -->|TaskRequest| service[TaskService<br/>lógica y transacciones]
        service -->|Task| repository[TaskRepository<br/>Spring Data JPA]
        service -->|TaskResponse| controller
        controller -.->|400, 405, 415| errors[GlobalExceptionHandler]
        service -.->|TaskNotFoundException: 404| errors
        repository -.->|fallo inesperado: 500| errors
    end

    errors -.->|error en JSON| client
    repository --> db[(PostgreSQL 18<br/>H2 en los tests)]
    flyway[Flyway] -->|V1__create_tasks.sql| db
```

| Capa | Tecnología |
|------|------------|
| Framework | Spring Boot 4.2.1 (Java 25) |
| Persistencia | Spring Data JPA + PostgreSQL 18; H2 en los tests |
| Esquema | Flyway |
| Contrato | OpenAPI 3.1 con `springdoc-openapi` 3.3.1 |
| Build | Maven Wrapper |
| Calidad | JUnit, MockMvc, Checkstyle y JaCoCo |

```text
src/main/java/com/tareas/
  controller/   TaskController: endpoints REST
  service/      TaskService: lógica de negocio y transacciones
  repository/   TaskRepository: consultas generadas por Spring Data
  model/        Task: entidad JPA
  dto/          TaskRequest, TaskResponse y ErrorResponse (record)
  exception/    Conversión de excepciones en respuestas JSON
  config/       Datos generales de OpenAPI
src/main/resources/db/migration/   Migraciones de Flyway
src/test/java/com/tareas/          Tests de integración
```

Maven no genera un lockfile: las versiones quedan fijadas en `pom.xml`, en el BOM de Spring Boot y en `.mvn/wrapper/`.

### Diferencias con el enunciado

| Enunciado | Este proyecto | Motivo |
|---|---|---|
| Spring Boot 3.2, Java 21 | Spring Boot 4.2.1, Java 25 | La rama 3.2 ya no tiene soporte OSS |
| H2 en memoria | PostgreSQL 18, y H2 solo en los tests | Los datos sobreviven a un reinicio |
| Lombok | Código explícito y `record` | Menos dependencias y ningún código oculto |
| Validación en la entidad | Validación en `TaskRequest` | El cliente no puede asignar `id` ni fechas |

## 🧭 Decisiones

- **Reemplazo completo en `PUT`:** es la semántica de HTTP y deja un único esquema de entrada. A cambio, quien quiera modificar un campo debe enviarlos todos.
- **H2 en la CI:** el runner no tiene Docker, así que los tests funcionan en cualquier equipo. A cambio, no prueban PostgreSQL, y hace falta la verificación manual de abajo.
- **Flyway en lugar de `ddl-auto=update`:** el esquema queda versionado, a cambio de escribir el SQL.

Detalle en los ADR: [arquitectura](docs/adr/0001-arquitectura-en-capas-spring-boot-4.md), [base de datos](docs/adr/0002-postgresql-18-y-h2-en-ci.md) y [OpenAPI](docs/adr/0003-contrato-openapi-con-springdoc.md). Además, reutilizar la conexión HTTP reduce la latencia mediana alrededor de un 32 %: método y resultados en [benchmarks](docs/benchmarks.md).

## ✅ Verificación

```powershell
.\mvnw.cmd test                      # tests, sin PostgreSQL ni .env
.\mvnw.cmd checkstyle:check@lint     # linter
.\mvnw.cmd clean verify              # todo, más el umbral de cobertura (60 %)
```

**30 tests** de integración, a través de la capa HTTP. Cobertura de JaCoCo, con el informe en `target/site/jacoco/index.html`:

| Paquete | Líneas |
|---|---|
| `controller`, `service`, `model`, `dto`, `config` | 100 % |
| `exception` | 90,91 % |
| Arranque (`TareasApplication`) | 33,33 % |
| **Total** | **95,45 %** |

El pipeline de GitLab ejecuta lo mismo en cada push ([`.gitlab-ci.yml`](.gitlab-ci.yml)).

### Persistencia tras un reinicio

1. Crear una tarea con el `curl.exe` del ejemplo y anotar su `id` (aquí, `1`).
2. Parar la API con Ctrl+C y comprobar que el puerto queda libre: `netstat -ano | Select-String ":8080.*LISTENING"` no debe mostrar nada.
3. Arrancarla de nuevo y pedir la tarea: `curl.exe -i http://127.0.0.1:8080/api/tasks/1`.
4. Verla directamente en PostgreSQL:

   ```powershell
   & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h 127.0.0.1 -p 5433 -U tasks_app -d tasks_db -c "SELECT id, title, completed, created_at FROM tasks"
   ```

5. Borrar solo esa tarea: `curl.exe -i -X DELETE http://127.0.0.1:8080/api/tasks/1`.

## 📦 Despliegue

```powershell
.\mvnw.cmd clean package
java -jar target/tareas-1.0.0.jar
curl.exe -i http://127.0.0.1:8080/actuator/health
```

El último comando debe responder `200` con `"status":"UP"`. En un servidor, las variables se definen en el entorno en lugar de en `.env`.

**Despliegue público: aplazado.** La API no tiene autenticación, así que por ahora solo escucha en el propio equipo.

## 🤖 Uso de IA

Qué se pidió, qué se cambió del borrador y cómo se verificó: [docs/uso-de-ia.md](docs/uso-de-ia.md).

## 🔭 Posibles ampliaciones

- Paginación con `Pageable`.
- Autenticación con Spring Security.
- Despliegue público.

<!-- BEGIN cc:que-se-valora -->
¡Hola! Me alegro de que estés trabajando en tu proyecto de Spring Boot Tareas. Para que tengas una idea clara de qué se valora cuando lo revise, he preparado esta sección.

## 📋 Qué se valora

Cuando revise tu proyecto, **lo que más pesa** es que la aplicación funcione correctamente y cumpla con todo lo que se pide en el enunciado. También le doy un **peso importante** a la calidad de tu código y a cómo has estructurado tu proyecto, buscando que sea limpio y bien organizado. El vídeo demo también tiene un **peso importante**, ya que me permite ver tu aplicación en acción y cómo la presentas. Finalmente, aunque con un **peso menor**, me fijaré en la documentación que incluyas y en las decisiones que hayas tomado, para entender tu proceso de pensamiento.

Recuerda que el enunciado del proyecto es la guía principal, y la evaluación no penalizará por cosas que no se pidan explícitamente en él.
<!-- END cc:que-se-valora -->
