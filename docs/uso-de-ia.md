# Uso de IA en el proyecto

- **Herramienta:** Claude Code (modelo Claude Opus 5.6).
- **Reparto:** la IA escribió el código, los tests y la documentación. El alumno aportó los prompts, fijó stack y alcance, y
  aprobó las decisiones antes de la implementación.

## 1. Prompts

1. **Diseño.** Crear solo `AGENTS.md`, sin código, a partir del enunciado, la rúbrica y las decisiones del alumno. Extracto:

   ```text
   Alcance estricto de esta Fase 1:
   - NO generes código Java todavía, NO descargues el zip ni crees pom.xml [...]
   - NO ejecutes git commit ni git push.
   - Crea únicamente AGENTS.md en la raíz del proyecto (UTF-8 sin BOM, saltos LF).
   ```

2. **Implementación.** Aprobar cinco propuestas, añadir cuatro ajustes y ejecutar la fase completa. Extracto:

   ```text
   - Evitar sintaxis exclusiva de Java 22-25 mientras no confirmemos el JDK del runner cloudrun.
   - Aclarar que en benchmarks.md debe explicarse la capa medida (HikariCP ya reutiliza conexiones JDBC [...])
   - En CI, calcular `Lines: NN.NN%` desde target/site/jacoco/jacoco.csv con awk (sin depender de Python).
   - Garantizar que application-test.properties sobrescribe url/username/password para correr sin .env.
   ```

Los requisitos están resumidos en [`PROMPT.md`](../PROMPT.md), y las reglas de trabajo, en [`AGENTS.md`](../AGENTS.md).

## 2. Borrador → cambio → motivo

| Borrador | Cambio | Motivo |
|---|---|---|
| Spring Boot 3.2 y Java 21 (enunciado) | Spring Boot 4.2.1 y Java 25 | 3.2 no tiene soporte OSS y no hay JDK 21 instalado |
| Lombok (enunciado) | Getters y setters explícitos; DTOs `record` | Decisión del alumno |
| H2 como única base (enunciado) | PostgreSQL 18, y H2 solo en los tests | Los datos deben sobrevivir a un reinicio |
| Vídeo con el código después de la demo | Código antes de la demo | En la TAREA_03 no quedó tiempo para explicarlo |
| Benchmark *keep-alive* sin más explicación | Se detalla qué conexión se mide | Aportado por el alumno: HikariCP ya reutiliza las JDBC |
| Esqueleto de Initializr: H2 en `runtime` y `spring-boot-h2console` | H2 en scope `test`, sin consola | H2 no debe llegar al JAR |
| Checkstyle 9.3, el que trae el plugin | Checkstyle 14.5.0 | El de serie es de 2022 |
| Conversión implícita de tipos en JSON | Desactivada | `"completed": "true"` se aceptaba como `true` |
| Tomcat en todas las interfaces, su valor por defecto | `server.address=127.0.0.1` | Lección de la TAREA_03: la API no tiene autenticación |

## 3. Errores detectados

- **Tests más lentos por un ajuste de la IA:** añadió `-Xshare:off` para ocultar un aviso de la JVM, pero esa opción desactiva
  la caché de clases y ralentiza el arranque. Se quitó; el aviso es inofensivo.
- **`updatedAt` antiguo en la respuesta del `PUT`:** `@PreUpdate` se ejecuta al enviar los cambios a la base, así que con
  `save()` la respuesta llevaría la fecha anterior. Se usa `saveAndFlush()`, y un test lo comprueba.
- **Posible test inestable:** comparar dos fechas consecutivas depende de la precisión del reloj. El test pone la fila en
  2020 y comprueba que `updatedAt` avanza, sin esperas.
- **Primer pipeline fallido:** el runner no tiene Java. El job debía avisarlo, pero terminó sin mensaje: con `pipefail`, el
  script de la IA se cortó al buscar `javac`. Ahora `scripts/ci-jdk.sh` instala un JDK 25 con versión y suma fijas.

## 4. Cómo se verificó

- `.\mvnw.cmd clean verify` con JDK 25: 30 tests, 95,45 % de líneas y 0 avisos de Checkstyle.
- Lo mismo con `-Djava.version=21`, para comprobar que el código compila para Java 21.
- **Fallos provocados** en una copia: con `save()` en lugar de `saveAndFlush()`, y con la conversión de tipos activada,
  fallaron justo los tests que cubren esos casos.
- Tests con un `.env` que apuntaba a una base inexistente: pasaron, así que no lo usan.
- API en marcha con H2: CRUD, filtro, búsqueda y errores 400, 404, 405 y 415 con `curl`.
- API en marcha con PostgreSQL 18: los comandos curl del README, otros errores 400 y 405, y el benchmark. Se midió dos veces:
  los tiempos absolutos variaron casi al doble, así que la conclusión usa la mejora relativa.
- Persistencia en PostgreSQL 18: se creó una tarea, el alumno reinició la API y la consultó con `psql`. Seguía ahí, con las
  mismas fechas, también por HTTP. El historial de Flyway muestra la migración 1 aplicada con éxito.
- Pipeline #7550 de GitLab en verde, en Linux: Checkstyle, tests y 95,45 % de líneas, igual que en local.
