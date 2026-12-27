package com.tareas.repository;

import com.tareas.model.Task;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data genera el SQL a partir del nombre de cada método. El id desempata fechas iguales. */
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findAllByOrderByCreatedAtDescIdDesc();

    List<Task> findByCompletedOrderByCreatedAtDescIdDesc(boolean completed);

    List<Task> findByTitleContainingIgnoreCaseOrderByCreatedAtDescIdDesc(String title);
}
