package com.sthreeconnect.dto;

import com.sthreeconnect.entity.MembershipStatus;
import com.sthreeconnect.entity.TaskStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class CollaborationDtos {

    public static class AddMemberRequest {
        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotBlank(message = "Phone is required")
        private String phone;

        @NotBlank(message = "Temporary password is required")
        @Size(min = 6, message = "Password must be at least 6 characters")
        private String password;

        private String specialty;
        @Min(value = 1, message = "Daily capacity must be at least 1")
        private Integer dailyCapacity = 10;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getSpecialty() { return specialty; }
        public void setSpecialty(String specialty) { this.specialty = specialty; }
        public Integer getDailyCapacity() { return dailyCapacity; }
        public void setDailyCapacity(Integer dailyCapacity) { this.dailyCapacity = dailyCapacity; }
    }

    public static class UpdateMemberRequest {
        private MembershipStatus status;
        private String specialty;
        @Min(value = 1, message = "Daily capacity must be at least 1")
        private Integer dailyCapacity;

        public MembershipStatus getStatus() { return status; }
        public void setStatus(MembershipStatus status) { this.status = status; }
        public String getSpecialty() { return specialty; }
        public void setSpecialty(String specialty) { this.specialty = specialty; }
        public Integer getDailyCapacity() { return dailyCapacity; }
        public void setDailyCapacity(Integer dailyCapacity) { this.dailyCapacity = dailyCapacity; }
    }

    public static class MemberResponse {
        private Long membershipId;
        private Long userId;
        private String fullName;
        private String email;
        private String phone;
        private MembershipStatus status;
        private String specialty;
        private Integer dailyCapacity;
        private Integer completedUnits;
        private Integer completedTasks;
        private LocalDateTime joinedAt;
        private LocalDateTime createdAt;

        public Long getMembershipId() { return membershipId; }
        public void setMembershipId(Long membershipId) { this.membershipId = membershipId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public MembershipStatus getStatus() { return status; }
        public void setStatus(MembershipStatus status) { this.status = status; }
        public String getSpecialty() { return specialty; }
        public void setSpecialty(String specialty) { this.specialty = specialty; }
        public Integer getDailyCapacity() { return dailyCapacity; }
        public void setDailyCapacity(Integer dailyCapacity) { this.dailyCapacity = dailyCapacity; }
        public Integer getCompletedUnits() { return completedUnits; }
        public void setCompletedUnits(Integer completedUnits) { this.completedUnits = completedUnits; }
        public Integer getCompletedTasks() { return completedTasks; }
        public void setCompletedTasks(Integer completedTasks) { this.completedTasks = completedTasks; }
        public LocalDateTime getJoinedAt() { return joinedAt; }
        public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateTaskRequest {
        @NotNull(message = "Assignee member is required")
        private Long assignedToId;

        private Long orderId;

        @NotBlank(message = "Task title is required")
        @Size(max = 160)
        private String title;

        private String description;

        @NotNull(message = "Target quantity is required")
        @Min(value = 1, message = "Target quantity must be at least 1")
        private Integer targetQuantity;

        private LocalDate dueDate;

        public Long getAssignedToId() { return assignedToId; }
        public void setAssignedToId(Long assignedToId) { this.assignedToId = assignedToId; }
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Integer getTargetQuantity() { return targetQuantity; }
        public void setTargetQuantity(Integer targetQuantity) { this.targetQuantity = targetQuantity; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    }

    public static class UpdateTaskProgressRequest {
        @Min(value = 0, message = "Completed quantity cannot be negative")
        private Integer completedQuantity;

        private TaskStatus status;

        public Integer getCompletedQuantity() { return completedQuantity; }
        public void setCompletedQuantity(Integer completedQuantity) { this.completedQuantity = completedQuantity; }
        public TaskStatus getStatus() { return status; }
        public void setStatus(TaskStatus status) { this.status = status; }
    }

    public static class TaskResponse {
        private Long id;
        private Long groupId;
        private Long assignedToId;
        private String assignedToName;
        private Long assignedById;
        private String assignedByName;
        private Long orderId;
        private String orderNumber;
        private String title;
        private String description;
        private Integer targetQuantity;
        private Integer completedQuantity;
        private TaskStatus status;
        private LocalDate dueDate;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getGroupId() { return groupId; }
        public void setGroupId(Long groupId) { this.groupId = groupId; }
        public Long getAssignedToId() { return assignedToId; }
        public void setAssignedToId(Long assignedToId) { this.assignedToId = assignedToId; }
        public String getAssignedToName() { return assignedToName; }
        public void setAssignedToName(String assignedToName) { this.assignedToName = assignedToName; }
        public Long getAssignedById() { return assignedById; }
        public void setAssignedById(Long assignedById) { this.assignedById = assignedById; }
        public String getAssignedByName() { return assignedByName; }
        public void setAssignedByName(String assignedByName) { this.assignedByName = assignedByName; }
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Integer getTargetQuantity() { return targetQuantity; }
        public void setTargetQuantity(Integer targetQuantity) { this.targetQuantity = targetQuantity; }
        public Integer getCompletedQuantity() { return completedQuantity; }
        public void setCompletedQuantity(Integer completedQuantity) { this.completedQuantity = completedQuantity; }
        public TaskStatus getStatus() { return status; }
        public void setStatus(TaskStatus status) { this.status = status; }
        public LocalDate getDueDate() { return dueDate; }
        public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateAnnouncementRequest {
        @NotBlank(message = "Announcement title is required")
        @Size(max = 160)
        private String title;

        @NotBlank(message = "Announcement content is required")
        private String content;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    public static class AnnouncementResponse {
        private Long id;
        private String title;
        private String content;
        private String authorName;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getAuthorName() { return authorName; }
        public void setAuthorName(String authorName) { this.authorName = authorName; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
