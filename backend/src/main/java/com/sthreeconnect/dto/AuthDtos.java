package com.sthreeconnect.dto;

import com.sthreeconnect.entity.MembershipStatus;
import com.sthreeconnect.entity.Role;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public class AuthDtos {

    public static class RegisterRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        private String email;

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "Please enter a valid phone number")
        private String phone;

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        private String password;

        @NotBlank(message = "Confirm password is required")
        private String confirmPassword;

        @NotNull(message = "Role is required")
        private Role role;

        // For SHG_MEMBER joining an existing group
        private Long groupId;
        private String groupCode;
        private String specialty;
        private Integer dailyCapacity;

        // For GROUP_LEADER creating a new group
        private String groupName;
        private String groupDescription;
        private String groupLocation;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getConfirmPassword() { return confirmPassword; }
        public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
        public Long getGroupId() { return groupId; }
        public void setGroupId(Long groupId) { this.groupId = groupId; }
        public String getGroupCode() { return groupCode; }
        public void setGroupCode(String groupCode) { this.groupCode = groupCode; }
        public String getSpecialty() { return specialty; }
        public void setSpecialty(String specialty) { this.specialty = specialty; }
        public Integer getDailyCapacity() { return dailyCapacity; }
        public void setDailyCapacity(Integer dailyCapacity) { this.dailyCapacity = dailyCapacity; }
        public String getGroupName() { return groupName; }
        public void setGroupName(String groupName) { this.groupName = groupName; }
        public String getGroupDescription() { return groupDescription; }
        public void setGroupDescription(String groupDescription) { this.groupDescription = groupDescription; }
        public String getGroupLocation() { return groupLocation; }
        public void setGroupLocation(String groupLocation) { this.groupLocation = groupLocation; }
    }

    public static class LoginRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        private String email;

        @NotBlank(message = "Password is required")
        private String password;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class UserResponse {
        private Long id;
        private String fullName;
        private String email;
        private String phone;
        private Role role;
        private Long groupId;
        private String groupName;
        private String groupCode;
        private MembershipStatus membershipStatus;
        private String specialty;
        private Integer dailyCapacity;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public Role getRole() { return role; }
        public void setRole(Role role) { this.role = role; }
        public Long getGroupId() { return groupId; }
        public void setGroupId(Long groupId) { this.groupId = groupId; }
        public String getGroupName() { return groupName; }
        public void setGroupName(String groupName) { this.groupName = groupName; }
        public String getGroupCode() { return groupCode; }
        public void setGroupCode(String groupCode) { this.groupCode = groupCode; }
        public MembershipStatus getMembershipStatus() { return membershipStatus; }
        public void setMembershipStatus(MembershipStatus membershipStatus) { this.membershipStatus = membershipStatus; }
        public String getSpecialty() { return specialty; }
        public void setSpecialty(String specialty) { this.specialty = specialty; }
        public Integer getDailyCapacity() { return dailyCapacity; }
        public void setDailyCapacity(Integer dailyCapacity) { this.dailyCapacity = dailyCapacity; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
