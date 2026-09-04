# ☕ API de Tareas — Spring Boot

## 🎯 Objetivo del proyecto

Construir el mismo CRUD de tareas que en los proyectos Node.js, pero con el **stack Java empresarial**: Spring Boot, JPA y una base de datos SQL. El objetivo es comparar ecosistemas y entender la **arquitectura en capas** que domina el desarrollo backend en Java.

Con este proyecto el alumno aprende:

- La arquitectura **Controller → Service → Repository → Entity**.
- Cómo **Spring Data JPA** genera las consultas SQL a partir de interfaces.
- El uso de **H2**, una base de datos SQL en memoria ideal para desarrollo y tests.
- Tests de integración con **JUnit 5** y MockMvc.

## 🏗️ Arquitectura

```
HTTP ──► TaskController ──► TaskService ──► TaskRepository ──► H2 (SQL)
         (capa REST)        (lógica de      (Spring Data       (en memoria)
                             negocio)        JPA)
```

| Capa | Tecnología |
|------|------------|
| Framework | Spring Boot 3.2 (Java 21) |
| Persistencia | Spring Data JPA + H2 |
| Build | Maven |
| Tests | JUnit 5 + MockMvc |
| Utilidades | Lombok, Bean Validation |

### Estructura del proyecto

```
src/main/java/com/tareas/
  TareasApplication.java        # Punto de entrada (@SpringBootApplication)
  controller/TaskController.java# Endpoints REST
  service/TaskService.java      # Lógica de negocio
  repository/TaskRepository.java# Interfaz JPA (queries autogeneradas)
  model/Task.java               # Entidad JPA (@Entity)
src/test/java/com/tareas/
  TaskControllerIntegrationTest.java
```

## ⚙️ Funcionalidades (endpoints)

| Método | Ruta | Acción |
|--------|------|--------|
| GET | `/api/tasks` | Listar todas las tareas |
| GET | `/api/tasks/{id}` | Obtener tarea por ID |
| POST | `/api/tasks` | Crear tarea |
| PUT | `/api/tasks/{id}` | Actualizar tarea |
| DELETE | `/api/tasks/{id}` | Eliminar tarea |
| GET | `/api/tasks/completed/{completed}` | Filtrar por estado |
| GET | `/api/tasks/search?title=palabra` | Buscar por título (case-insensitive) |

Modelo `Task`: `id`, `title`, `description`, `completed`, `createdAt`, `updatedAt`.

## 💡 Solución

1. **Cada capa tiene una sola responsabilidad**: el *controller* traduce HTTP ↔ Java, el *service* contiene las reglas de negocio y el *repository* habla con la base de datos. Esta separación hace el código testeable y mantenible.
2. **Spring Data JPA elimina el SQL manual**: declarando métodos como `findByCompletedOrderByCreatedAtDesc(...)` o `findByTitleContainingIgnoreCase(...)` en la interfaz, Spring genera la implementación automáticamente.
3. **Auditoría automática**: `createdAt` y `updatedAt` se rellenan solos con callbacks de JPA (`@PrePersist` / `@PreUpdate`).
4. **Validación declarativa**: anotaciones de Bean Validation (`@NotBlank`) en la entidad; Spring devuelve `400 Bad Request` automáticamente si no se cumplen.
5. **Tests de integración reales**: levantan el contexto de Spring con H2 y prueban el flujo CRUD completo a través de la capa HTTP.

## 🚀 Cómo ejecutar

Requisitos: **Java 21+** y **Maven 3.6+**.

```bash
mvn spring-boot:run      # arranca en http://localhost:8080
mvn test                 # ejecuta los tests
```

### Ejemplo de uso

```bash
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{"title": "Aprender Spring Boot", "description": "Capas y JPA"}'

curl http://localhost:8080/api/tasks
```

## 🔭 Posibles ampliaciones

- Paginación con `Pageable`.
- Autenticación con Spring Security.
- Documentación con Swagger/OpenAPI.
- Sustituir H2 por PostgreSQL en producción.

<!-- BEGIN cc:que-se-valora -->
¡Hola! Me alegro de que estés trabajando en tu proyecto de Spring Boot Tareas. Para que tengas una idea clara de qué se valora cuando lo revise, he preparado esta sección.

## 📋 Qué se valora

Cuando revise tu proyecto, **lo que más pesa** es que la aplicación funcione correctamente y cumpla con todo lo que se pide en el enunciado. También le doy un **peso importante** a la calidad de tu código y a cómo has estructurado tu proyecto, buscando que sea limpio y bien organizado. El vídeo demo también tiene un **peso importante**, ya que me permite ver tu aplicación en acción y cómo la presentas. Finalmente, aunque con un **peso menor**, me fijaré en la documentación que incluyas y en las decisiones que hayas tomado, para entender tu proceso de pensamiento.

Recuerda que el enunciado del proyecto es la guía principal, y la evaluación no penalizará por cosas que no se pidan explícitamente en él.
<!-- END cc:que-se-valora -->
