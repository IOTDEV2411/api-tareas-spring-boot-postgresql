package com.tareas.controller;

import com.tareas.dto.ErrorResponse;
import com.tareas.dto.TaskRequest;
import com.tareas.dto.TaskResponse;
import com.tareas.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping(path = "/api/tasks", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Tareas", description = "CRUD, filtro por estado y búsqueda por título")
@ApiResponse(responseCode = "500", description = "Error interno",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    @Operation(summary = "Listar todas las tareas, primero las más recientes")
    @ApiResponse(responseCode = "200", description = "Lista de tareas")
    public List<TaskResponse> findAll() {
        return taskService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una tarea por su ID")
    @ApiResponse(responseCode = "200", description = "Tarea encontrada")
    @ApiResponse(responseCode = "400", description = "ID no numérico",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "La tarea no existe",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public TaskResponse findById(@PathVariable Long id) {
        return taskService.findById(id);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Crear una tarea")
    @ApiResponse(responseCode = "201", description = "Tarea creada; su URL va en la cabecera Location")
    @ApiResponse(responseCode = "400", description = "Datos no válidos o JSON mal formado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "415", description = "Content-Type distinto de application/json",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<TaskResponse> create(@Valid @RequestBody TaskRequest request) {
        TaskResponse created = taskService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Reemplazar una tarea",
            description = "Reemplazo completo: title es obligatorio y, si faltan description o completed, "
                    + "vuelven a su valor por defecto (\"\" y false).")
    @ApiResponse(responseCode = "200", description = "Tarea reemplazada")
    @ApiResponse(responseCode = "400", description = "Datos, JSON o ID no válidos",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "La tarea no existe",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "415", description = "Content-Type distinto de application/json",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public TaskResponse update(@PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        return taskService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una tarea")
    @ApiResponse(responseCode = "204", description = "Tarea eliminada", content = @Content)
    @ApiResponse(responseCode = "400", description = "ID no numérico",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "La tarea no existe",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public void delete(@PathVariable Long id) {
        taskService.delete(id);
    }

    @GetMapping("/completed/{completed}")
    @Operation(summary = "Filtrar tareas por estado")
    @ApiResponse(responseCode = "200", description = "Tareas con ese estado")
    @ApiResponse(responseCode = "400", description = "El estado no es true ni false",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public List<TaskResponse> findByCompleted(@PathVariable boolean completed) {
        return taskService.findByCompleted(completed);
    }

    @GetMapping("/search")
    @Operation(summary = "Buscar tareas por título, sin distinguir mayúsculas")
    @ApiResponse(responseCode = "200", description = "Tareas cuyo título contiene el texto")
    @ApiResponse(responseCode = "400", description = "Falta title o está en blanco",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public List<TaskResponse> searchByTitle(
            @RequestParam @NotBlank(message = "no puede estar en blanco") String title) {
        return taskService.searchByTitle(title);
    }
}
