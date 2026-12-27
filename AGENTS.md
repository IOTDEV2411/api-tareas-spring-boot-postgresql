# AGENTS.md — API de Tareas (Spring Boot 4 + PostgreSQL 18 + OpenAPI 3)

Guía para agentes de IA en este repositorio. Complementa `README.md` (enunciado), `PROMPT.md` (requisitos) y
`..\..\CLAUDE.md` (rúbrica, CI y lecciones). Si algo se contradice, se pregunta al alumno.

**Reglas permanentes**

- Decidir antes de implementar; aprobar una fase no autoriza la siguiente.
- Ningún `git commit` ni `git push` sin autorización explícita.
- No usar ni instalar skills de terceros (ni `skills.sh`).
- Ficheros en UTF-8 sin BOM, con saltos LF (salvo `*.cmd` y `*.bat`).

## 1. Contexto real y trazabilidad con la rúbrica

### Entorno (Windows, verificado el 2026-12-27)

- Proyecto en `D:\` (NTFS compartido), con `core.filemode=false` y `core.autocrlf=input`.
- JDK activo: Java 25.0.1 LTS. No hay JDK 17 ni 21.
- Sin Maven ni Gradle globales: se usa Maven Wrapper (`mvnw` / `mvnw.cmd`).
- PostgreSQL 18 nativo (`postgresql-x64-18`) en `127.0.0.1:5433`, UTF8, locale `Spanish_Peru.1252`.
- MySQL84 está detenido y no se usa. Puerto `8080` libre.
- `psql` no está en el PATH: usar `C:\Program Files\PostgreSQL\18\bin\psql.exe`. `ffprobe` tampoco está en el PATH.

### Mapeo de `microproyecto-software-v1` (v1.1)

La tabla describe objetivos: ningún ítem se da por cumplido sin evidencia (fichero, comando o URL).

| Ítem | Cómo se cubre |
|---|---|
| `fn_se_instala` | `.\mvnw.cmd clean verify` / `./mvnw clean verify` |
| `fn_arranca_local` | `.\mvnw.cmd spring-boot:run` en `http://127.0.0.1:8080` |
| `fn_flujo_principal_funciona` | CRUD completo de `/api/tasks` |
| `fn_persistencia_efectiva` | Reinicio de la API con datos en `tasks_db` (sección 7) |
| `fn_validaciones_de_entrada` | Jakarta Bean Validation en `TaskRequest`, con 400 |
| `fn_manejo_errores_consistente` | `@RestControllerAdvice` y JSON `{ "error": "..." }` |
| `fn_funciones_completas_del_enunciado` | Los 7 endpoints del README |
| `fn_features_extra_pertinentes` | OpenAPI y Swagger UI |
| `fn_estados_intermedios_ui` | **N/A:** API sin frontend; Swagger UI es documentación |
| `fn_deploy_publico_accesible` | **Aplazado** por decisión del alumno; se hará constar en el README |
| `cq_estructura_carpetas_clara` | Paquetes por capa (sección 2) |
| `cq_nombres_descriptivos` | Nombres del dominio; nada de `tmp`, `data2` o `aux` |
| `cq_separacion_responsabilidades` | Controller, service, repository y DTOs separados |
| `cq_dependencias_lockeadas` | Maven no tiene lockfile: versiones exactas en `pom.xml`, BOM de Spring Boot y Maven Wrapper fijado. Explicarlo en el README |
| `cq_tests_minimos` | JUnit 5 + MockMvc, `mvnw test` |
| `cq_linter_configurado` | Checkstyle con `checkstyle.xml` versionado |
| `cq_sin_secretos_en_repo` | `.env` ignorado, `.env.example` versionado |
| `cq_arquitectura_razonada` | Dependencias en un solo sentido entre capas y ADR 0001 |
| `cq_cobertura_alta` | JaCoCo, en el README y en GitLab |
| `cq_ci_funcional` | `.gitlab-ci.yml` con el último pipeline en verde |
| `dc_readme_presente`, `dc_seccion_uso`, `dc_comandos_verificacion` | README ampliado, con comandos ejecutados literalmente |
| `dc_env_example` | `.env.example` con todas las variables |
| `dc_diagrama_arquitectura` | Mermaid en el README, con flujos de error |
| `dc_decisiones_documentadas`, `dc_adrs_o_decision_log` | Sección «Decisiones» y `docs/adr/` |
| `dc_cambios_ia_documentados` | `docs/uso-de-ia.md` |
| `dc_justificacion_cuantitativa` | `docs/benchmarks.md` |
| `dc_instrucciones_deploy` | `mvnw clean package`, `java -jar` y comprobación con `curl.exe` |
| Ítems `vd_*` (10) | Guion y checklist de la sección 8 |

### Estado de `..\..\CLAUDE.md`

Revisado el 2026-12-27: **ya está actualizado**. Incluye la evaluación de la TAREA_03 (9/10, vídeo de 7:55) y la
publicación de la TAREA_04 en el portafolio (`proxy-inverso-traefik-docker`).

## 2. Stack fijado y estructura

### Versiones

Consultadas el 2026-12-27 en `start.spring.io/metadata/client` y Maven Central. Aprobadas por el alumno el
2026-12-27.

| Pieza | Versión | Motivo |
|---|---|---|
| Java | 25 LTS | Único LTS instalado; ofrecido por Initializr |
| Spring Boot | **4.2.1** | Versión por defecto de Initializr; soporte OSS hasta el 2027-12-31 |
| `springdoc-openapi-starter-webmvc-ui` | **3.3.1** | Construido sobre Spring Boot 4.2.0. Initializr propone la 3.2.1 |
| PostgreSQL Driver, H2, Flyway, JUnit | Las del BOM de Boot | No fijarlas a mano |
| JaCoCo | 0.8.16 | Soporta Java 25 de forma oficial desde la 0.8.14 |
| `maven-checkstyle-plugin` | 3.6.0 | Con `checkstyle` declarado aparte (sección 6) |

Descartadas: 4.1.4 + springdoc 3.2.0 (soporte OSS solo hasta el 2027-07-31); 3.2 (la del README) y 3.5.x, sin soporte
OSS; y 4.0.x, cuyo soporte termina el 2026-12-31.

**Sintaxis:** sin sintaxis ni APIs exclusivas de Java 22–25. El código compila también con `-Djava.version=21`.

### Dependencias

- IDs de Initializr: `web`, `data-jpa`, `validation`, `postgresql`, `h2`, `flyway`, `actuator`, `springdoc-openapi`.
- En Boot 4 los starters están modularizados: `spring-boot-starter-webmvc`, `spring-boot-starter-flyway` y sus
  equivalentes de test, como `spring-boot-starter-webmvc-test`. Revisar el `pom.xml` generado.
- Flyway necesita además `flyway-database-postgresql`; comprobar que Initializr lo añade.
- H2 va en scope `test`: corregirlo si Initializr lo genera en `runtime`.
- **Sin Lombok**, aunque el README lo mencione. Tampoco Testcontainers, Spring Security ni `Pageable`.
- Cualquier otra dependencia requiere autorización.

### Esquema: Flyway frente a `ddl-auto`

**Decisión: Flyway + `spring.jpa.hibernate.ddl-auto=validate`.** El esquema queda versionado y revisable; Hibernate
solo comprueba que la entidad coincide. `ddl-auto=update` no deja historial ni gestiona renombrados o borrados.

- Una sola migración para ambos motores: `V1__create_tasks.sql`, con SQL común (`GENERATED BY DEFAULT AS IDENTITY`,
  `TIMESTAMP WITH TIME ZONE`).
- Una migración ya aplicada no se edita: se crea la siguiente.

### Estructura

```text
.
├── .env                       # local, no versionado
├── .env.example
├── .gitattributes
├── .gitignore
├── .gitlab-ci.yml
├── .mvn/wrapper/
├── AGENTS.md
├── PROMPT.md
├── README.md
├── checkstyle.xml
├── mvnw / mvnw.cmd
├── pom.xml
├── docs/
│   ├── adr/                   # NNNN-titulo.md
│   ├── benchmarks.md
│   └── uso-de-ia.md
├── scripts/
│   ├── ci-jdk.sh              # solo CI: instala el JDK en el runner
│   └── Benchmark.java         # java scripts/Benchmark.java, con la API en marcha
└── src/
    ├── main/
    │   ├── java/com/tareas/
    │   │   ├── TareasApplication.java
    │   │   ├── config/        # OpenApiConfig
    │   │   ├── controller/    # TaskController
    │   │   ├── dto/           # TaskRequest, TaskResponse, ErrorResponse (record)
    │   │   ├── exception/     # TaskNotFoundException, GlobalExceptionHandler
    │   │   ├── model/         # Task (@Entity)
    │   │   ├── repository/    # TaskRepository
    │   │   └── service/       # TaskService
    │   └── resources/
    │       ├── application.properties
    │       └── db/migration/  # V1__create_tasks.sql
    └── test/
        ├── java/com/tareas/   # TaskControllerIntegrationTest, OpenApiIntegrationTest
        └── resources/application-test.properties
```

## 3. Convenciones REST, DTOs, validación y errores

### Endpoints

| Método y ruta | Éxito | Errores |
|---|---|---|
| `GET /api/tasks` | 200, array de `TaskResponse` | 500 |
| `GET /api/tasks/{id}` | 200 `TaskResponse` | 400, 404, 500 |
| `POST /api/tasks` | 201 `TaskResponse` + `Location` | 400, 500 |
| `PUT /api/tasks/{id}` | 200 `TaskResponse` | 400, 404, 500 |
| `DELETE /api/tasks/{id}` | 204 sin cuerpo | 400, 404, 500 |
| `GET /api/tasks/completed/{completed}` | 200, array | 400, 500 |
| `GET /api/tasks/search?title=palabra` | 200, array; sin distinguir mayúsculas | 400, 500 |

Además: `/actuator/health`, `/v3/api-docs` y `/swagger-ui/index.html`. Abrir siempre en `127.0.0.1:8080`. De Actuator
solo se expone `health`.

### Modelo `Task`

| Campo | Tipo | Reglas |
|---|---|---|
| `id` | `Long` | Autogenerado, inmutable |
| `title` | `String` | Obligatorio, con `trim`, no en blanco, máximo 255 |
| `description` | `String` | Por defecto `""`, máximo 2000 |
| `completed` | `boolean` | Por defecto `false` |
| `createdAt` | `Instant` | `@PrePersist`, `updatable = false` |
| `updatedAt` | `Instant` | `@PrePersist` y `@PreUpdate` |

Los máximos se validan con `@Size`: sin él, un texto más largo que la columna acabaría en un 500.

### Reglas

- La entidad `@Entity` no sale del service: el controller recibe `TaskRequest` y devuelve `TaskResponse`. Así un cliente
  no puede asignar `id`, `createdAt` ni `updatedAt` (*mass assignment*).
- La validación va en `TaskRequest`, no en la entidad como sugiere el README. El `trim` y los valores por defecto se
  aplican en su constructor compacto.
- Getters, setters y constructores explícitos en `Task`; inyección por constructor en controller y service.
- **`PUT` es un reemplazo completo:** `title` es obligatorio; si faltan `description` o `completed`, toman
  su valor por defecto. `POST` y `PUT` comparten `TaskRequest`, y el esquema OpenAPI lo indica.
- `@PreUpdate` se ejecuta en el *flush*: usar `saveAndFlush` antes de crear la respuesta, o devolverá el `updatedAt`
  anterior. Si nada cambia, Hibernate no actualiza la fila ni `updatedAt`.
- PostgreSQL guarda microsegundos: truncar los `Instant` a `ChronoUnit.MICROS` para que `POST` y `GET` coincidan.

### Errores

**Formato elegido: `{ "error": "mensaje claro" }`** en todos los códigos, con el `record` `ErrorResponse`. No se usa
`ProblemDetail` (RFC 9457): se mantiene el contrato de la TAREA_03, más simple de comparar.

| Código | Casos |
|---|---|
| 400 | Validación, JSON malformado, `id` no numérico, `completed` inválido, `title` de búsqueda ausente o en blanco |
| 404 | ID inexistente y ruta desconocida |
| 405, 415 | Método o `Content-Type` no admitidos: el handler genérico no debe convertirlos en 500 |
| 500 | Mensaje genérico; el detalle solo va al log |

- Spring ya tiene una interfaz `org.springframework.web.ErrorResponse`: cuidado con el import.
- `spring.jackson.mapper.allow-coercion-of-scalars=false`: `"completed": "true"` responde 400.
- Spring convierte `yes`, `on` y `1` en `true`: para probar un `completed` inválido, usar un valor como `quizas`.

## 4. Configuración, PostgreSQL y perfiles

### Variables (`.env.example`)

```properties
SERVER_ADDRESS=127.0.0.1
SERVER_PORT=8080
DB_URL=jdbc:postgresql://127.0.0.1:5433/tasks_db
DB_USERNAME=tu_usuario
DB_PASSWORD=tu_password
```

### Carga en `application.properties`

```properties
spring.config.import=optional:file:.env[.properties]
server.address=${SERVER_ADDRESS:127.0.0.1}
server.port=${SERVER_PORT:8080}
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
```

- Spring Boot no lee `.env` por sí solo: lo hace `spring.config.import`, relativo al directorio de arranque.
  Alternativa: variables de sesión en PowerShell (`$env:DB_PASSWORD = '...'`).
- `.env` se interpreta como `.properties`: valores sin comillas, y `\` se escribe `\\`.
- Credenciales nunca en el código, en `application.properties` ni como valor por defecto.
- Siempre `127.0.0.1`, nunca `localhost`: PostgreSQL solo escucha en IPv4.
- Crear `tasks_db` es un paso manual que se documentará en el README; Flyway crea las tablas, no la base.

### Perfiles

| Perfil | Base de datos | Uso |
|---|---|---|
| (por defecto) | PostgreSQL 18, `tasks_db` | Desarrollo y demo |
| `test` | H2 en memoria | Tests locales y CI |
| `test-pg` (opcional, **no implementado**) | PostgreSQL 18, `tasks_test` | Contraste con el motor real |

- `application-test.properties` define `spring.datasource.url`, `username` y `password` con valores literales de H2: los
  tests corren sin `.env` y, si existe, no lo usan.
- URL de `test`: `jdbc:h2:mem:tasks_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`.
- Cada test parte de una tabla vacía (limpieza en `@BeforeEach`) y no depende del orden.
- **Si se implementa `test-pg`:** añadir `DB_TEST_URL` a `.env.example` y abortar antes de cualquier borrado si la base no termina en `_test`.
- H2 imita a PostgreSQL, pero no es PostgreSQL: la verificación manual de la sección 7 no es opcional.

## 5. Higiene Git y build portable (NTFS ↔ Linux)

```gitattributes
* text=auto eol=lf
mvnw text eol=lf
*.sh text eol=lf
*.cmd text eol=crlf
*.bat text eol=crlf
*.jar binary
*.png binary
```

- `.gitignore`: `target/`, `.env`, `.env.*` con la excepción `!.env.example`, `.m2/` y ficheros del IDE.
- Con `core.filemode=false`, Git no detecta el permiso de ejecución. Antes del commit autorizado, con `mvnw` ya en el
  índice (`git add mvnw`): `git update-index --chmod=+x mvnw`.
- Comprobarlo con `git ls-files -s mvnw`: debe mostrar `100755`.

## 6. CI en GitLab (`gitlab.codecrypto.academy`)

- Job con `tags: [cloudrun]` y ejecutor shell sin Docker: sin `image:`, `services:` ni Testcontainers.
- **Primer paso, diagnóstico:** `java -version`, `javac -version`, `echo $JAVA_HOME`, `ls -la mvnw` y
  `./mvnw --version`. Los fallos de las sondas de Java no deben impedir ver el resto.
- **El runner no trae Java** (confirmado en el pipeline #7549). `scripts/ci-jdk.sh` descarga Temurin JDK 25 en
  `$CI_PROJECT_DIR/.jdk`, con versión fija y suma SHA-256, y se cachea. Para actualizarlo, cambiar ambas en el script.
- GitLab ejecuta los scripts con `pipefail`: un comando inexistente dentro de `$(...)` corta el job sin mensaje.
- Caché dentro del proyecto: `MAVEN_OPTS=-Dmaven.repo.local=$CI_PROJECT_DIR/.m2/repository` y
  `MAVEN_USER_HOME=$CI_PROJECT_DIR/.m2`, que guarda también la distribución del wrapper.
- Pasos: diagnóstico → Checkstyle → tests con perfil `test` → informe de JaCoCo.

### Linter: Checkstyle

- `maven-checkstyle-plugin` 3.6.0 usa por defecto Checkstyle 9.3, de 2022. Se declara la 14.5.0 como
  dependencia del plugin; la combinación está verificada con JDK 25.
- Checkstyle 13.x y 14.x exigen JDK 21 o superior para ejecutarse.
- Se prefiere a Spotless con google-java-format porque ese formateador depende de APIs internas de `javac`, sensibles a
  cada versión del JDK.

### Cobertura: JaCoCo 0.8.16

- Informes XML, CSV y HTML en `target/site/jacoco/`. Umbral: 60 % en dominio y 40 % global.
- JaCoCo no escribe el porcentaje en el log: el job lo calcula con `awk` desde `target/site/jacoco/jacoco.csv`, sin
  depender de Python, e imprime `Lines: NN.NN%`. GitLab lo lee con
  `coverage: '/Lines\s*:\s*(\d+(?:\.\d+)?)%/'`.
- El informe HTML se publica como artefacto. `coverage_report` con formato `jacoco` queda fuera hasta confirmar que la
  versión de GitLab lo admite.
- Si Surefire define `argLine`, incluir `@{argLine}` para no anular el agente de JaCoCo.

## 7. Pruebas, persistencia y benchmark

### `TaskControllerIntegrationTest`

- JUnit 5 + MockMvc + `@SpringBootTest`, con `@ActiveProfiles("test")`.
- Sin mocks por defecto. Si hace falta alguno (p. ej. para provocar el 500), usar `@MockitoBean`: `@MockBean` ya no existe
  en Spring Boot 4.
- Cubrir los 7 endpoints, `Location` en `POST`, `createdAt` inmutable y `updatedAt` posterior tras `PUT`.
- 400: `title` vacío o ausente, JSON roto, `id` no numérico y `completed` inválido.
- 404: ID inexistente en `GET`, `PUT` y `DELETE`, y ruta desconocida.
- 500: respuesta genérica, sin stack trace.
- Un cliente que envía `id` o `createdAt` no los modifica.

### `OpenApiIntegrationTest`

- `/v3/api-docs`: 200 en JSON, con las rutas y métodos esperados.
- `/swagger-ui/index.html`: 200 en HTML.

### Persistencia real en `tasks_db`

1. `POST /api/tasks` → 201; anotar el ID.
2. Detener la API con Ctrl+C y comprobar con `netstat -ano` que `:8080` queda libre.
3. Volver a arrancarla y pedir `GET /api/tasks/{id}` → la tarea sigue ahí.
4. Consultar la tabla con `psql.exe -h 127.0.0.1 -p 5433 -d tasks_db`.
5. Eliminar **únicamente** la tarea de prueba, por su ID.

### `docs/benchmarks.md`

- Contra PostgreSQL 18 local, con calentamiento previo de la JVM y número de peticiones indicado.
- Comparar conexión reutilizada (*keep-alive*) frente a una conexión por petición, con el mismo cliente. No lanzar un
  proceso `curl` por petición: se mediría el arranque del proceso.
- **Explicar la capa medida.** HikariCP ya reutiliza las conexiones JDBC, así que *keep-alive* solo mide la conexión HTTP.
  Para medir la de base de datos, comparar el pool con una conexión JDBC directa.
- Tabla con p50 y p95, conclusión y límites. Solo números medidos, nunca estimados.

## 8. Documentación, entregables y vídeo

### Documentación

- `docs/adr/`, con contexto / decisión / consecuencias. Como mínimo:
  - `0001`: arquitectura en capas, Spring Boot 4, sin Lombok y DTOs `record`.
  - `0002`: PostgreSQL 18 en desarrollo y H2 en CI.
  - `0003`: contrato OpenAPI con `springdoc-openapi`.
- `docs/uso-de-ia.md`: prompts, tabla borrador → cambio → motivo, errores detectados y verificación. Se escribe a medida
  que se trabaja.
- `docs/benchmarks.md`: según la sección 7.
- `README.md`: Mermaid con flujos de error y OpenAPI, badges de GitLab, comandos verificados literalmente, diferencias
  con el enunciado (Boot 4, Java 25, PostgreSQL, sin Lombok) y deploy público aplazado. El bloque `cc:que-se-valora`
  queda intacto. Solo se modifica en la fase que lo autorice.

### Guion de vídeo (6:00–6:30, nunca más de 7:30)

La TAREA_03 duró 7:55 y perdió `vd_muestra_codigo_decision` por falta de tiempo.

| Bloque | Tiempo |
|---|---|
| 1. Intro y problema | ~30 s |
| 2. Diagrama Mermaid | ~30 s |
| 3. **Código Java a pantalla completa:** una decisión, línea por línea | ~60 s |
| 4. Demo: los 7 endpoints con `curl.exe`, un 400 y un 404; Swagger UI, solo como apoyo breve | **Tope: 2:30** |
| 5. Tests, cobertura y pipeline en verde | ~45 s |
| 6. Cierre: «qué logré», «qué aprendí», «qué mejoraría», «próximos pasos» | ~40 s |

- **Orden aprobado:** el código va **antes** de la demo, para que un retraso no lo deje fuera.
- **Demo con curl:** el curso pide probar los endpoints con comandos curl. Usar los de «Probar los endpoints con curl» del
  README, en ese orden y ya cargados en el historial de la terminal. Ajustar el `id` al de la tarea creada.
- Los bloques suman 5:55; el resto es margen para cambiar de ventana y copiar comandos. Ensayar con cronómetro.
- Validar pistas de audio y vídeo y duración con `ffprobe` (hay que instalarlo o indicar su ruta).
