package com.tareas.dto;

import com.tareas.model.Task;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Únicos campos que puede enviar el cliente: id, createdAt y updatedAt se ignoran. */
@Schema(description = "Datos de una tarea. En PUT reemplazan a los anteriores: "
        + "si faltan description o completed, vuelven a su valor por defecto.")
public record TaskRequest(
        @Schema(description = "Se eliminan los espacios de los extremos", example = "Aprender Spring Boot")
        @NotBlank(message = "es obligatorio y no puede estar en blanco")
        @Size(max = Task.TITLE_MAX_LENGTH, message = "no puede superar los {max} caracteres")
        String title,

        @Schema(example = "Capas y JPA", defaultValue = "")
        @Size(max = Task.DESCRIPTION_MAX_LENGTH, message = "no puede superar los {max} caracteres")
        String description,

        @Schema(example = "false", defaultValue = "false")
        Boolean completed) {

    public TaskRequest {
        title = title == null ? null : title.strip();
        description = description == null ? "" : description;
        completed = completed != null && completed;
    }
}
