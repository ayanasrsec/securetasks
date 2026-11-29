package com.example.democyber.repository;

import com.example.democyber.domain.Task;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * All methods are derived queries, so Spring Data builds them as parameterized
 * statements. No string concatenation means no SQL injection.
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByOwnerUsernameOrderByCreatedAtDesc(String ownerUsername);

    List<Task> findByOwnerUsernameAndTitleContainingIgnoreCaseOrderByCreatedAtDesc(
            String ownerUsername, String titlePart);

    Optional<Task> findByIdAndOwnerUsername(Long id, String ownerUsername);
}
