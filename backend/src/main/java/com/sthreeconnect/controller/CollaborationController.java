package com.sthreeconnect.controller;

import com.sthreeconnect.dto.CollaborationDtos.*;
import com.sthreeconnect.dto.DashboardDtos.NotificationResponse;
import com.sthreeconnect.entity.User;
import com.sthreeconnect.security.SecurityUtils;
import com.sthreeconnect.service.CollaborationService;
import com.sthreeconnect.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CollaborationController {

    private final CollaborationService collaborationService;
    private final NotificationService notificationService;
    private final SecurityUtils securityUtils;

    public CollaborationController(CollaborationService collaborationService,
                                   NotificationService notificationService,
                                   SecurityUtils securityUtils) {
        this.collaborationService = collaborationService;
        this.notificationService = notificationService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/tasks")
    public ResponseEntity<TaskResponse> createTask(@Valid @RequestBody CreateTaskRequest req) {
        User leader = securityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(collaborationService.createTask(leader, req));
    }

    @GetMapping("/tasks/group")
    public List<TaskResponse> getGroupTasks() {
        User leader = securityUtils.getCurrentUser();
        return collaborationService.getGroupTasks(leader);
    }

    @GetMapping("/tasks/my")
    public List<TaskResponse> getMyTasks() {
        User user = securityUtils.getCurrentUser();
        return collaborationService.getMyTasks(user);
    }

    @PatchMapping("/tasks/{taskId}/progress")
    public TaskResponse updateTaskProgress(@PathVariable Long taskId, @Valid @RequestBody UpdateTaskProgressRequest req) {
        User user = securityUtils.getCurrentUser();
        return collaborationService.updateTaskProgress(user, taskId, req);
    }

    @GetMapping("/notifications")
    public List<NotificationResponse> getMyNotifications() {
        User user = securityUtils.getCurrentUser();
        return notificationService.getMyNotifications(user);
    }

    @PatchMapping("/notifications/{id}/read")
    public Map<String, String> markAsRead(@PathVariable Long id) {
        User user = securityUtils.getCurrentUser();
        notificationService.markAsRead(user, id);
        return Map.of("message", "Notification marked as read");
    }

    @PatchMapping("/notifications/read-all")
    public Map<String, String> markAllAsRead() {
        User user = securityUtils.getCurrentUser();
        notificationService.markAllAsRead(user);
        return Map.of("message", "All notifications marked as read");
    }
}
