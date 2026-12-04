package com.sthreeconnect.service;

import com.sthreeconnect.dto.CollaborationDtos.*;
import com.sthreeconnect.entity.*;
import com.sthreeconnect.exception.BadRequestException;
import com.sthreeconnect.exception.ForbiddenException;
import com.sthreeconnect.exception.ResourceNotFoundException;
import com.sthreeconnect.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class CollaborationService {

    private final GroupMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final ProductionTaskRepository taskRepository;
    private final OrderRepository orderRepository;
    private final OrderAllocationRepository allocationRepository;
    private final GroupAnnouncementRepository announcementRepository;
    private final GroupAccessService groupAccessService;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public CollaborationService(GroupMemberRepository memberRepository,
                                UserRepository userRepository,
                                ProductionTaskRepository taskRepository,
                                OrderRepository orderRepository,
                                OrderAllocationRepository allocationRepository,
                                GroupAnnouncementRepository announcementRepository,
                                GroupAccessService groupAccessService,
                                PasswordEncoder passwordEncoder,
                                NotificationService notificationService) {
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
        this.orderRepository = orderRepository;
        this.allocationRepository = allocationRepository;
        this.announcementRepository = announcementRepository;
        this.groupAccessService = groupAccessService;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> getGroupMembers(User user) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        List<GroupMember> members = user.getRole() == Role.GROUP_LEADER
                ? memberRepository.findByGroupIdOrderByCreatedAtDesc(group.getId())
                : memberRepository.findByGroupIdAndStatusOrderByCreatedAtDesc(group.getId(), MembershipStatus.APPROVED);

        return members.stream().map(this::toMemberResponse).toList();
    }

    @Transactional
    public MemberResponse addMemberByLeader(User leader, AddMemberRequest req) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        String email = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("An account with this email already exists");
        }

        User memberUser = new User();
        memberUser.setFullName(req.getFullName().trim());
        memberUser.setEmail(email);
        memberUser.setPhone(req.getPhone().trim());
        memberUser.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        memberUser.setRole(Role.SHG_MEMBER);
        memberUser.setIsActive(true);
        memberUser = userRepository.save(memberUser);

        GroupMember gm = new GroupMember();
        gm.setGroup(group);
        gm.setUser(memberUser);
        gm.setStatus(MembershipStatus.APPROVED);
        gm.setSpecialty(req.getSpecialty() != null && !req.getSpecialty().isBlank() ? req.getSpecialty().trim() : "General Craft");
        gm.setDailyCapacity(req.getDailyCapacity() != null ? req.getDailyCapacity() : 10);
        gm.setJoinedAt(LocalDateTime.now());
        gm = memberRepository.save(gm);

        notificationService.notify(
                memberUser,
                "Added to " + group.getName(),
                "Group Leader " + leader.getFullName() + " added you as an approved member of " + group.getName() + ".",
                "MEMBERSHIP"
        );

        return toMemberResponse(gm);
    }

    @Transactional
    public MemberResponse updateMember(User leader, Long membershipId, UpdateMemberRequest req) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        GroupMember gm = memberRepository.findById(membershipId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership record not found"));
        if (!gm.getGroup().getId().equals(group.getId())) {
            throw new ForbiddenException("Cannot manage members of another SHG group");
        }

        if (req.getStatus() != null) {
            gm.setStatus(req.getStatus());
            if (req.getStatus() == MembershipStatus.APPROVED && gm.getJoinedAt() == null) {
                gm.setJoinedAt(LocalDateTime.now());
            }
            notificationService.notify(
                    gm.getUser(),
                    "Membership " + req.getStatus().name(),
                    "Your request to join " + group.getName() + " was " + req.getStatus().name().toLowerCase(Locale.ROOT) + ".",
                    "MEMBERSHIP"
            );
        }
        if (req.getSpecialty() != null) {
            gm.setSpecialty(req.getSpecialty().trim());
        }
        if (req.getDailyCapacity() != null) {
            gm.setDailyCapacity(req.getDailyCapacity());
        }
        gm = memberRepository.save(gm);
        return toMemberResponse(gm);
    }

    @Transactional
    public TaskResponse createTask(User leader, CreateTaskRequest req) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        User assignee = userRepository.findById(req.getAssignedToId())
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
        GroupMember membership = memberRepository.findByUserId(assignee.getId())
                .orElseThrow(() -> new BadRequestException("Selected user is not a group member"));
        if (!membership.getGroup().getId().equals(group.getId()) || membership.getStatus() != MembershipStatus.APPROVED) {
            throw new BadRequestException("Task can only be assigned to an approved member of your group");
        }

        Order order = null;
        if (req.getOrderId() != null) {
            order = orderRepository.findById(req.getOrderId())
                    .orElseThrow(() -> new ResourceNotFoundException("Linked order not found"));
            if (!order.getGroup().getId().equals(group.getId())) {
                throw new ForbiddenException("Linked order belongs to another SHG group");
            }
        }

        ProductionTask task = new ProductionTask();
        task.setGroup(group);
        task.setAssignedTo(assignee);
        task.setAssignedBy(leader);
        task.setOrder(order);
        task.setTitle(req.getTitle().trim());
        task.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        task.setTargetQuantity(req.getTargetQuantity());
        task.setCompletedQuantity(0);
        task.setStatus(TaskStatus.ASSIGNED);
        task.setDueDate(req.getDueDate());
        task = taskRepository.save(task);

        notificationService.notify(
                assignee,
                "New Production Task Assigned",
                "Task '" + task.getTitle() + "' (target: " + task.getTargetQuantity() + ") assigned by " + leader.getFullName() + ".",
                "TASK"
        );

        return toTaskResponse(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getGroupTasks(User leader) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        return taskRepository.findByGroupIdOrderByCreatedAtDesc(group.getId())
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getMyTasks(User user) {
        return taskRepository.findByAssignedToIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    @Transactional
    public TaskResponse updateTaskProgress(User user, Long taskId, UpdateTaskProgressRequest req) {
        ProductionTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Production task not found"));

        boolean isLeaderOfGroup = user.getRole() == Role.GROUP_LEADER
                && task.getGroup().getLeader().getId().equals(user.getId());
        boolean isAssignee = task.getAssignedTo().getId().equals(user.getId());

        if (!isLeaderOfGroup && !isAssignee) {
            throw new ForbiddenException("You do not have permission to update this task");
        }

        if (req.getCompletedQuantity() != null) {
            if (req.getCompletedQuantity() > task.getTargetQuantity()) {
                throw new BadRequestException("Completed quantity cannot exceed target quantity (" + task.getTargetQuantity() + ")");
            }
            task.setCompletedQuantity(req.getCompletedQuantity());
        }

        if (req.getStatus() != null) {
            task.setStatus(req.getStatus());
            if (req.getStatus() == TaskStatus.COMPLETED && req.getCompletedQuantity() == null) {
                task.setCompletedQuantity(task.getTargetQuantity());
            }
        } else if (req.getCompletedQuantity() != null) {
            if (req.getCompletedQuantity() == 0) {
                task.setStatus(TaskStatus.ASSIGNED);
            } else if (req.getCompletedQuantity() < task.getTargetQuantity()) {
                task.setStatus(TaskStatus.IN_PROGRESS);
            } else {
                task.setStatus(TaskStatus.COMPLETED);
            }
        }

        task = taskRepository.save(task);

        if (isAssignee) {
            notificationService.notify(
                    task.getGroup().getLeader(),
                    "Task Progress Updated",
                    user.getFullName() + " updated '" + task.getTitle() + "' to " + task.getStatus()
                            + " (" + task.getCompletedQuantity() + "/" + task.getTargetQuantity() + ").",
                    "TASK"
            );
        }

        return toTaskResponse(task);
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(User leader, CreateAnnouncementRequest req) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        GroupAnnouncement announcement = new GroupAnnouncement();
        announcement.setGroup(group);
        announcement.setAuthor(leader);
        announcement.setTitle(req.getTitle().trim());
        announcement.setContent(req.getContent().trim());
        announcement = announcementRepository.save(announcement);

        List<GroupMember> approved = memberRepository.findByGroupIdAndStatusOrderByCreatedAtDesc(group.getId(), MembershipStatus.APPROVED);
        for (GroupMember gm : approved) {
            notificationService.notify(
                    gm.getUser(),
                    "Group Announcement: " + announcement.getTitle(),
                    announcement.getContent(),
                    "ANNOUNCEMENT"
            );
        }

        return toAnnouncementResponse(announcement);
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getGroupAnnouncements(User user) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        return announcementRepository.findTop20ByGroupIdOrderByCreatedAtDesc(group.getId())
                .stream()
                .map(this::toAnnouncementResponse)
                .toList();
    }

    private MemberResponse toMemberResponse(GroupMember gm) {
        User u = gm.getUser();
        int completedUnits = allocationRepository.findByMemberIdOrderByCreatedAtDesc(u.getId())
                .stream()
                .mapToInt(OrderAllocation::getCompletedQuantity)
                .sum();
        int completedTasks = (int) taskRepository.countByAssignedToIdAndStatus(u.getId(), TaskStatus.COMPLETED);

        MemberResponse dto = new MemberResponse();
        dto.setMembershipId(gm.getId());
        dto.setUserId(u.getId());
        dto.setFullName(u.getFullName());
        dto.setEmail(u.getEmail());
        dto.setPhone(u.getPhone());
        dto.setStatus(gm.getStatus());
        dto.setSpecialty(gm.getSpecialty());
        dto.setDailyCapacity(gm.getDailyCapacity());
        dto.setCompletedUnits(completedUnits);
        dto.setCompletedTasks(completedTasks);
        dto.setJoinedAt(gm.getJoinedAt());
        dto.setCreatedAt(gm.getCreatedAt());
        return dto;
    }

    private TaskResponse toTaskResponse(ProductionTask t) {
        TaskResponse dto = new TaskResponse();
        dto.setId(t.getId());
        dto.setGroupId(t.getGroup().getId());
        dto.setAssignedToId(t.getAssignedTo().getId());
        dto.setAssignedToName(t.getAssignedTo().getFullName());
        dto.setAssignedById(t.getAssignedBy().getId());
        dto.setAssignedByName(t.getAssignedBy().getFullName());
        if (t.getOrder() != null) {
            dto.setOrderId(t.getOrder().getId());
            dto.setOrderNumber(t.getOrder().getOrderNumber());
        }
        dto.setTitle(t.getTitle());
        dto.setDescription(t.getDescription());
        dto.setTargetQuantity(t.getTargetQuantity());
        dto.setCompletedQuantity(t.getCompletedQuantity());
        dto.setStatus(t.getStatus());
        dto.setDueDate(t.getDueDate());
        dto.setCreatedAt(t.getCreatedAt());
        return dto;
    }

    private AnnouncementResponse toAnnouncementResponse(GroupAnnouncement a) {
        AnnouncementResponse dto = new AnnouncementResponse();
        dto.setId(a.getId());
        dto.setTitle(a.getTitle());
        dto.setContent(a.getContent());
        dto.setAuthorName(a.getAuthor().getFullName());
        dto.setCreatedAt(a.getCreatedAt());
        return dto;
    }
}
