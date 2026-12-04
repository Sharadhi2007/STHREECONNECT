package com.sthreeconnect.service;

import com.sthreeconnect.dto.AuthDtos.*;
import com.sthreeconnect.dto.DashboardDtos.ShgGroupResponse;
import com.sthreeconnect.entity.*;
import com.sthreeconnect.exception.BadRequestException;
import com.sthreeconnect.exception.ResourceNotFoundException;
import com.sthreeconnect.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ShgGroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public AuthService(UserRepository userRepository,
                       ShgGroupRepository groupRepository,
                       GroupMemberRepository groupMemberRepository,
                       CartRepository cartRepository,
                       PasswordEncoder passwordEncoder,
                       NotificationService notificationService) {
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.cartRepository = cartRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Transactional
    public UserResponse register(RegisterRequest req) {
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match");
        }
        String normalizedEmail = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("An account with this email already exists");
        }

        User user = new User();
        user.setFullName(req.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(req.getPhone().trim());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRole(req.getRole());
        user.setIsActive(true);
        user = userRepository.save(user);

        if (req.getRole() == Role.CUSTOMER) {
            Cart cart = new Cart();
            cart.setCustomer(user);
            cartRepository.save(cart);
        } else if (req.getRole() == Role.GROUP_LEADER) {
            createGroupForLeader(user, req);
        } else if (req.getRole() == Role.SHG_MEMBER) {
            requestMembershipForUser(user, req);
        }

        return toUserResponse(user);
    }

    private void createGroupForLeader(User leader, RegisterRequest req) {
        if (req.getGroupName() == null || req.getGroupName().isBlank()) {
            throw new BadRequestException("SHG group name is required for Group Leader registration");
        }
        if (req.getGroupLocation() == null || req.getGroupLocation().isBlank()) {
            throw new BadRequestException("SHG group location is required for Group Leader registration");
        }
        String groupName = req.getGroupName().trim();
        if (groupRepository.existsByNameIgnoreCase(groupName)) {
            throw new BadRequestException("An SHG group with this name already exists");
        }

        String code = (req.getGroupCode() != null && !req.getGroupCode().isBlank())
                ? req.getGroupCode().trim().toUpperCase(Locale.ROOT)
                : generateUniqueGroupCode(groupName);
        if (groupRepository.existsByRegistrationCodeIgnoreCase(code)) {
            throw new BadRequestException("Group registration code is already in use");
        }

        ShgGroup group = new ShgGroup();
        group.setName(groupName);
        group.setDescription(req.getGroupDescription() != null ? req.getGroupDescription().trim() : "");
        group.setLocation(req.getGroupLocation().trim());
        group.setRegistrationCode(code);
        group.setLeader(leader);
        group.setContactPhone(leader.getPhone());
        group.setContactEmail(leader.getEmail());
        groupRepository.save(group);

        notificationService.notify(
                leader,
                "Welcome to SthreeConnect",
                "Your SHG group '" + group.getName() + "' is active. Share group code " + code + " with members to join.",
                "SUCCESS"
        );
    }

    private void requestMembershipForUser(User memberUser, RegisterRequest req) {
        ShgGroup group = null;
        if (req.getGroupId() != null) {
            group = groupRepository.findById(req.getGroupId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected SHG group not found"));
        } else if (req.getGroupCode() != null && !req.getGroupCode().isBlank()) {
            group = groupRepository.findByRegistrationCodeIgnoreCase(req.getGroupCode().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("No SHG group matches the entered code"));
        } else {
            throw new BadRequestException("Please select an SHG group or enter a group code to join");
        }

        GroupMember gm = new GroupMember();
        gm.setGroup(group);
        gm.setUser(memberUser);
        gm.setStatus(MembershipStatus.PENDING);
        gm.setSpecialty(req.getSpecialty() != null && !req.getSpecialty().isBlank() ? req.getSpecialty().trim() : "General Craft");
        gm.setDailyCapacity(req.getDailyCapacity() != null && req.getDailyCapacity() >= 1 ? req.getDailyCapacity() : 10);
        groupMemberRepository.save(gm);

        notificationService.notify(
                group.getLeader(),
                "New Member Join Request",
                memberUser.getFullName() + " has requested to join " + group.getName() + ".",
                "MEMBERSHIP"
        );
        notificationService.notify(
                memberUser,
                "Join Request Sent",
                "Your request to join " + group.getName() + " is pending approval from the Group Leader.",
                "INFO"
        );
    }

    private String generateUniqueGroupCode(String groupName) {
        String prefix = groupName.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (prefix.length() > 4) prefix = prefix.substring(0, 4);
        if (prefix.isEmpty()) prefix = "SHG";
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
    }

    @Transactional
    public UserResponse updateProfile(User user, String fullName, String phone) {
        if (fullName != null && !fullName.isBlank()) {
            user.setFullName(fullName.trim());
        }
        if (phone != null && !phone.isBlank()) {
            user.setPhone(phone.trim());
        }
        user = userRepository.save(user);
        return toUserResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse toUserResponse(User user) {
        UserResponse dto = new UserResponse();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole());
        dto.setCreatedAt(user.getCreatedAt());

        if (user.getRole() == Role.GROUP_LEADER) {
            groupRepository.findByLeaderId(user.getId()).ifPresent(g -> {
                dto.setGroupId(g.getId());
                dto.setGroupName(g.getName());
                dto.setGroupCode(g.getRegistrationCode());
                dto.setMembershipStatus(MembershipStatus.APPROVED);
            });
        } else if (user.getRole() == Role.SHG_MEMBER) {
            groupMemberRepository.findByUserId(user.getId()).ifPresent(gm -> {
                dto.setGroupId(gm.getGroup().getId());
                dto.setGroupName(gm.getGroup().getName());
                dto.setGroupCode(gm.getGroup().getRegistrationCode());
                dto.setMembershipStatus(gm.getStatus());
                dto.setSpecialty(gm.getSpecialty());
                dto.setDailyCapacity(gm.getDailyCapacity());
            });
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public List<ShgGroupResponse> listAllGroups() {
        return groupRepository.findAll().stream().map(g -> {
            ShgGroupResponse dto = new ShgGroupResponse();
            dto.setId(g.getId());
            dto.setName(g.getName());
            dto.setDescription(g.getDescription());
            dto.setLocation(g.getLocation());
            dto.setRegistrationCode(g.getRegistrationCode());
            dto.setLeaderName(g.getLeader().getFullName());
            dto.setContactPhone(g.getContactPhone());
            dto.setContactEmail(g.getContactEmail());
            dto.setMemberCount(groupMemberRepository.countByGroupIdAndStatus(g.getId(), MembershipStatus.APPROVED));
            return dto;
        }).toList();
    }

    @Transactional(readOnly = true)
    public ShgGroupResponse getGroupById(Long id) {
        ShgGroup g = groupRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SHG group not found"));
        ShgGroupResponse dto = new ShgGroupResponse();
        dto.setId(g.getId());
        dto.setName(g.getName());
        dto.setDescription(g.getDescription());
        dto.setLocation(g.getLocation());
        dto.setRegistrationCode(g.getRegistrationCode());
        dto.setLeaderName(g.getLeader().getFullName());
        dto.setContactPhone(g.getContactPhone());
        dto.setContactEmail(g.getContactEmail());
        dto.setMemberCount(groupMemberRepository.countByGroupIdAndStatus(g.getId(), MembershipStatus.APPROVED));
        return dto;
    }
}
