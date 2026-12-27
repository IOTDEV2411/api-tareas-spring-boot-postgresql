package com.tareas.dto;

import com.tareas.model.Task;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Tarea guardada")
public record TaskResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Aprender Spring Boot") String title,
        @Schema(example = "Capas y JPA") String description,
        @Schema(example = "false") boolean completed,
        Instant createdAt,
        Instant updatedAt) {

    public static TaskResponse from(Task task) {
        return new TaskResponse(task.getId(), task.getTitle(), task.getDescription(), task.isCompleted(),
                task.getCreatedAt(), task.getUpdatedAt());
    }
}
