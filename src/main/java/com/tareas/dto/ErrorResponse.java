package com.tareas.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Formato único de error de la API. No confundir con org.springframework.web.ErrorResponse. */
@Schema(description = "Error de la API")
public record ErrorResponse(@Schema(example = "Mensaje claro del error") String error) {
}
