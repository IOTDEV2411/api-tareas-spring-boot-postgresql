package com.tareas.service;

import com.tareas.dto.TaskRequest;
import com.tareas.dto.TaskResponse;
import com.tareas.exception.TaskNotFoundException;
import com.tareas.model.Task;
import com.tareas.repository.TaskRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public List<TaskResponse> findAll() {
        return toResponses(taskRepository.findAllByOrderByCreatedAtDescIdDesc());
    }

    public List<TaskResponse> findByCompleted(boolean completed) {
        return toResponses(taskRepository.findByCompletedOrderByCreatedAtDescIdDesc(completed));
    }

    public List<TaskResponse> searchByTitle(String title) {
        return toResponses(
                taskRepository.findByTitleContainingIgnoreCaseOrderByCreatedAtDescIdDesc(title.strip()));
    }

    public TaskResponse findById(Long id) {
        return TaskResponse.from(getTask(id));
    }

    @Transactional
    public TaskResponse create(TaskRequest request) {
        Task task = new Task(request.title(), request.description(), request.completed());
        return TaskResponse.from(taskRepository.save(task));
    }

    /** Reemplazo completo: TaskRequest ya trae los valores por defecto de los campos ausentes. */
    @Transactional
    public TaskResponse update(Long id, TaskRequest request) {
        Task task = getTask(id);
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setCompleted(request.completed());
        // @PreUpdate se ejecuta en el flush: con save() la respuesta llevaría el updatedAt anterior.
        return TaskResponse.from(taskRepository.saveAndFlush(task));
    }

    @Transactional
    public void delete(Long id) {
        taskRepository.delete(getTask(id));
    }

    private Task getTask(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }

    private static List<TaskResponse> toResponses(List<Task> tasks) {
        return tasks.stream().map(TaskResponse::from).toList();
    }
}
