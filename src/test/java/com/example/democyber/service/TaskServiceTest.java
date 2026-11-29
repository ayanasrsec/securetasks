package com.example.democyber.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.democyber.domain.Task;
import com.example.democyber.dto.TaskRequest;
import com.example.democyber.repository.TaskRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository tasks;

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService(tasks, registry);
    }

    @Test
    void createStoresTaskForOwnerAndCountsIt() {
        when(tasks.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task created = service.create("alice", new TaskRequest("Write report", "details", false));

        assertEquals("alice", created.getOwnerUsername());
        assertEquals(1.0, registry.counter("tasks.created").count());
    }

    @Test
    void readingSomeoneElsesTaskIsReportedAsNotFound() {
        when(tasks.findByIdAndOwnerUsername(1L, "bob")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.get("bob", 1L));

        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void searchUsesTheParameterizedRepositoryQuery() {
        when(tasks.findByOwnerUsernameAndTitleContainingIgnoreCaseOrderByCreatedAtDesc("alice", "rep"))
                .thenReturn(List.of());

        service.list("alice", "  rep ");

        verify(tasks).findByOwnerUsernameAndTitleContainingIgnoreCaseOrderByCreatedAtDesc("alice", "rep");
    }
}
