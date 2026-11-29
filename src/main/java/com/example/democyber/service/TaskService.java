package com.example.democyber.service;

import com.example.democyber.domain.Task;
import com.example.democyber.dto.TaskRequest;
import com.example.democyber.repository.TaskRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class TaskService {

    private final TaskRepository tasks;
    private final Counter tasksCreated;

    public TaskService(TaskRepository tasks, MeterRegistry registry) {
        this.tasks = tasks;
        this.tasksCreated = Counter.builder("tasks.created").description("Tasks created").register(registry);
    }

    public Task create(String owner, TaskRequest request) {
        Task saved = tasks.save(new Task(owner, request.title(), request.description(), Boolean.TRUE.equals(request.done())));
        tasksCreated.increment();
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Task> list(String owner, String search) {
        if (search == null || search.isBlank()) {
            return tasks.findByOwnerUsernameOrderByCreatedAtDesc(owner);
        }
        return tasks.findByOwnerUsernameAndTitleContainingIgnoreCaseOrderByCreatedAtDesc(owner, search.trim());
    }

    @Transactional(readOnly = true)
    public Task get(String owner, Long id) {
        return findOwned(owner, id);
    }

    public Task update(String owner, Long id, TaskRequest request) {
        Task task = findOwned(owner, id);
        task.setTitle(request.title());
        task.setDescription(request.description());
        if (request.done() != null) {
            task.setDone(request.done());
        }
        return task;
    }

    public void delete(String owner, Long id) {
        tasks.delete(findOwned(owner, id));
    }

    /**
     * The owner is part of the query. A task that belongs to someone else is reported as
     * "not found" (404), which prevents IDOR (guessing other users' ids).
     */
    private Task findOwned(String owner, Long id) {
        return tasks.findByIdAndOwnerUsername(id, owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
    }
}