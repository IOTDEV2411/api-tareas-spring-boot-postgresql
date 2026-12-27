package com.tareas;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tareas.model.Task;
import com.tareas.repository.TaskRepository;
import java.sql.Timestamp;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskControllerIntegrationTest {

    private static final String TASKS = "/api/tasks";
    private static final long MISSING_ID = 999_999L;
    private static final Instant PAST = Instant.parse("2020-01-01T00:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void emptyTable() {
        taskRepository.deleteAll();
    }

    // --- Camino feliz ---

    @Test
    void createsTaskWithDefaultsAndLocation() throws Exception {
        mockMvc.perform(post(TASKS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "  Aprender Spring Boot  "}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Aprender Spring Boot"))
                .andExpect(jsonPath("$.description").value(""))
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(header().string("Location", endsWith(TASKS + "/" + onlyTask().getId())));

        assertEquals(onlyTask().getCreatedAt(), onlyTask().getUpdatedAt());
    }

    @Test
    void ignoresFieldsTheClientMustNotSet() throws Exception {
        mockMvc.perform(post(TASKS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id": 999999, "title": "Tarea", "createdAt": "2020-01-01T00:00:00Z",
                         "updatedAt": "2020-01-01T00:00:00Z"}"""))
                .andExpect(status().isCreated());

        Task task = onlyTask();
        assertTrue(task.getId() != MISSING_ID);
        assertTrue(task.getCreatedAt().isAfter(PAST));
        assertTrue(task.getUpdatedAt().isAfter(PAST));
    }

    @Test
    void listsNewestFirst() throws Exception {
        save("Primera", false);
        save("Segunda", false);

        mockMvc.perform(get(TASKS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Segunda", "Primera")));
    }

    @Test
    void findsTaskById() throws Exception {
        Task task = save("Tarea", true);

        mockMvc.perform(get(TASKS + "/{id}", task.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(task.getId()))
                .andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    void replacesTaskKeepingCreatedAtAndRenewingUpdatedAt() throws Exception {
        Task task = save("Antes", true);
        // Fechas en el pasado: updatedAt debe avanzar sin depender de esperas ni de la precisión del reloj.
        jdbcTemplate.update("UPDATE tasks SET created_at = ?, updated_at = ? WHERE id = ?",
                Timestamp.from(PAST), Timestamp.from(PAST), task.getId());

        mockMvc.perform(put(TASKS + "/{id}", task.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id": 999999, "title": "Después", "createdAt": "2030-01-01T00:00:00Z"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(task.getId()))
                .andExpect(jsonPath("$.title").value("Después"))
                // Reemplazo completo: los campos ausentes vuelven a su valor por defecto.
                .andExpect(jsonPath("$.description").value(""))
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.createdAt").value(PAST.toString()))
                // La respuesta ya lleva la fecha nueva: comprueba saveAndFlush.
                .andExpect(jsonPath("$.updatedAt").value(not(PAST.toString())));

        assertEquals(PAST, onlyTask().getCreatedAt());
        assertTrue(onlyTask().getUpdatedAt().isAfter(PAST));
    }

    @Test
    void deletesTask() throws Exception {
        Task task = save("Tarea", false);

        mockMvc.perform(delete(TASKS + "/{id}", task.getId()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertEquals(0, taskRepository.count());
    }

    @Test
    void filtersByCompleted() throws Exception {
        save("Pendiente", false);
        save("Hecha", true);

        mockMvc.perform(get(TASKS + "/completed/true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Hecha")));
        mockMvc.perform(get(TASKS + "/completed/false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Pendiente")));
    }

    @Test
    void searchesByTitleIgnoringCaseAndEscapingWildcards() throws Exception {
        save("Aprender SPRING Boot", false);
        save("Comprar pan", false);

        mockMvc.perform(get(TASKS + "/search").param("title", "spring"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Aprender SPRING Boot")));
        mockMvc.perform(get(TASKS + "/search").param("title", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // --- 400 ---

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{\"title\": null}",
        "{\"title\": \"\"}",
        "{\"title\": \"   \"}"
    })
    void rejectsMissingOrBlankTitle(String body) throws Exception {
        mockMvc.perform(post(TASKS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("title es obligatorio y no puede estar en blanco"));

        assertEquals(0, taskRepository.count());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "{\"title\": ",
        "{\"title\": \"Tarea\", \"completed\": \"true\"}",
        "{\"title\": \"Tarea\", \"completed\": \"quizas\"}"
    })
    void rejectsMissingMalformedOrWronglyTypedBody(String body) throws Exception {
        mockMvc.perform(post(TASKS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("JSON")));
    }

    @Test
    void acceptsMaximumLengthsAndRejectsLongerTexts() throws Exception {
        mockMvc.perform(post(TASKS).contentType(MediaType.APPLICATION_JSON).content(bodyWithLengths(255, 2000)))
                .andExpect(status().isCreated());
        mockMvc.perform(post(TASKS).contentType(MediaType.APPLICATION_JSON).content(bodyWithLengths(256, 2001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("description no puede superar los 2000 caracteres; "
                        + "title no puede superar los 255 caracteres"));
    }

    @Test
    void rejectsInvalidBodyOnPutWithoutChangingTheTask() throws Exception {
        Task task = save("Original", false);

        mockMvc.perform(put(TASKS + "/{id}", task.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"completed": true}"""))
                .andExpect(status().isBadRequest());

        assertEquals("Original", onlyTask().getTitle());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/abc", "/completed/quizas"})
    void rejectsInvalidPathValues(String path) throws Exception {
        mockMvc.perform(get(TASKS + path))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("Valor no válido")));
    }

    @Test
    void rejectsSearchWithoutTitleOrBlank() throws Exception {
        mockMvc.perform(get(TASKS + "/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Falta el parámetro title"));
        mockMvc.perform(get(TASKS + "/search").param("title", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("title no puede estar en blanco"));
    }

    // --- 404, 405, 415 ---

    @Test
    void returns404ForMissingTask() throws Exception {
        String expected = "No existe la tarea con id " + MISSING_ID;

        mockMvc.perform(get(TASKS + "/{id}", MISSING_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value(expected));
        mockMvc.perform(put(TASKS + "/{id}", MISSING_ID).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Tarea"}"""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value(expected));
        mockMvc.perform(delete(TASKS + "/{id}", MISSING_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value(expected));
    }

    @Test
    void returns404ForUnknownRoute() throws Exception {
        mockMvc.perform(get("/api/desconocida"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Ruta no encontrada"));
    }

    @Test
    void returns405ForUnsupportedMethod() throws Exception {
        mockMvc.perform(patch(TASKS))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.error").value("Método PATCH no permitido en esta ruta"));
    }

    @Test
    void returns415ForUnsupportedContentType() throws Exception {
        mockMvc.perform(post(TASKS).contentType(MediaType.TEXT_PLAIN).content("Tarea"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("Content-Type no admitido: usa application/json"));
    }

    // --- 500: único caso con mock, porque exige un fallo de la base de datos ---

    @Nested
    class WhenTheDatabaseFails {

        @MockitoBean
        private TaskRepository failingRepository;

        @Test
        void returnsGenericErrorWithoutInternalDetails() throws Exception {
            when(failingRepository.findAllByOrderByCreatedAtDescIdDesc())
                    .thenThrow(new IllegalStateException("detalle interno"));

            mockMvc.perform(get(TASKS))
                    .andExpect(status().isInternalServerError())
                    .andExpect(content().json("""
                            {"error": "Error interno del servidor"}"""))
                    .andExpect(content().string(not(containsString("detalle interno"))));
        }
    }

    private Task save(String title, boolean completed) {
        return taskRepository.saveAndFlush(new Task(title, "Descripción", completed));
    }

    private Task onlyTask() {
        assertEquals(1, taskRepository.count());
        return taskRepository.findAll().get(0);
    }

    private static String bodyWithLengths(int title, int description) {
        return "{\"title\": \"" + "t".repeat(title) + "\", \"description\": \"" + "d".repeat(description) + "\"}";
    }
}
