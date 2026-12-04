package com.sthreeconnect.repository;

import com.sthreeconnect.entity.ProductionTask;
import com.sthreeconnect.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductionTaskRepository extends JpaRepository<ProductionTask, Long> {
    List<ProductionTask> findByGroupIdOrderByCreatedAtDesc(Long groupId);
    List<ProductionTask> findByAssignedToIdOrderByCreatedAtDesc(Long userId);
    long countByGroupIdAndStatusNot(Long groupId, TaskStatus status);
    long countByAssignedToIdAndStatus(Long userId, TaskStatus status);
}
