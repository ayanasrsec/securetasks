package com.example.democyber.web;

import com.example.democyber.dto.TaskRequest;
import com.example.democyber.dto.TaskResponse;
import com.example.democyber.service.TaskService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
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

/** The owner always comes from the verified JWT (principal), never from the request body. */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService service;

    public TaskController(TaskService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(Principal principal, @Valid @RequestBody TaskRequest request) {
        return TaskResponse.from(service.create(principal.getName(), request));
    }

    @GetMapping
    public List<TaskResponse> list(Principal principal, @RequestParam(name = "q", required = false) String search) {
        return service.list(principal.getName(), search).stream().map(TaskResponse::from).toList();
    }

    @GetMapping("/{id}")
    public TaskResponse get(Principal principal, @PathVariable Long id) {
        return TaskResponse.from(service.get(principal.getName(), id));
    }

    @PutMapping("/{id}")
    public TaskResponse update(Principal principal, @PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        return TaskResponse.from(service.update(principal.getName(), id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Principal principal, @PathVariable Long id) {
        service.delete(principal.getName(), id);
    }
}
