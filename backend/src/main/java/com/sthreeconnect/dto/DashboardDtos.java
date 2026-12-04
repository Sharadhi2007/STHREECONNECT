package com.sthreeconnect.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class DashboardDtos {

    public static class ShgGroupResponse {
        private Long id;
        private String name;
        private String description;
        private String location;
        private String registrationCode;
        private String leaderName;
        private String contactPhone;
        private String contactEmail;
        private Long memberCount;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getRegistrationCode() { return registrationCode; }
        public void setRegistrationCode(String registrationCode) { this.registrationCode = registrationCode; }
        public String getLeaderName() { return leaderName; }
        public void setLeaderName(String leaderName) { this.leaderName = leaderName; }
        public String getContactPhone() { return contactPhone; }
        public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
        public String getContactEmail() { return contactEmail; }
        public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
        public Long getMemberCount() { return memberCount; }
        public void setMemberCount(Long memberCount) { this.memberCount = memberCount; }
    }

    public static class NotificationResponse {
        private Long id;
        private String title;
        private String message;
        private String type;
        private Boolean isRead;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public Boolean getIsRead() { return isRead; }
        public void setIsRead(Boolean isRead) { this.isRead = isRead; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class MemberDashboardSummary {
        private String memberName;
        private String groupName;
        private String membershipStatus;
        private long assignedTasks;
        private long pendingTasks;
        private long completedTasks;
        private long assignedAllocations;
        private int totalCompletedUnits;
        private BigDecimal estimatedEarnings;
        private long unreadNotifications;

        public String getMemberName() { return memberName; }
        public void setMemberName(String memberName) { this.memberName = memberName; }
        public String getGroupName() { return groupName; }
        public void setGroupName(String groupName) { this.groupName = groupName; }
        public String getMembershipStatus() { return membershipStatus; }
        public void setMembershipStatus(String membershipStatus) { this.membershipStatus = membershipStatus; }
        public long getAssignedTasks() { return assignedTasks; }
        public void setAssignedTasks(long assignedTasks) { this.assignedTasks = assignedTasks; }
        public long getPendingTasks() { return pendingTasks; }
        public void setPendingTasks(long pendingTasks) { this.pendingTasks = pendingTasks; }
        public long getCompletedTasks() { return completedTasks; }
        public void setCompletedTasks(long completedTasks) { this.completedTasks = completedTasks; }
        public long getAssignedAllocations() { return assignedAllocations; }
        public void setAssignedAllocations(long assignedAllocations) { this.assignedAllocations = assignedAllocations; }
        public int getTotalCompletedUnits() { return totalCompletedUnits; }
        public void setTotalCompletedUnits(int totalCompletedUnits) { this.totalCompletedUnits = totalCompletedUnits; }
        public BigDecimal getEstimatedEarnings() { return estimatedEarnings; }
        public void setEstimatedEarnings(BigDecimal estimatedEarnings) { this.estimatedEarnings = estimatedEarnings; }
        public long getUnreadNotifications() { return unreadNotifications; }
        public void setUnreadNotifications(long unreadNotifications) { this.unreadNotifications = unreadNotifications; }
    }

    public static class LeaderDashboardSummary {
        private String leaderName;
        private String groupName;
        private long totalMembers;
        private long pendingJoinRequests;
        private long activeProducts;
        private long totalOrders;
        private long pendingOrders;
        private long ordersInProduction;
        private long completedOrders;
        private long pendingTasks;
        private BigDecimal totalRevenue;
        private BigDecimal totalExpenses;
        private BigDecimal netProfit;
        private long unreadNotifications;

        public String getLeaderName() { return leaderName; }
        public void setLeaderName(String leaderName) { this.leaderName = leaderName; }
        public String getGroupName() { return groupName; }
        public void setGroupName(String groupName) { this.groupName = groupName; }
        public long getTotalMembers() { return totalMembers; }
        public void setTotalMembers(long totalMembers) { this.totalMembers = totalMembers; }
        public long getPendingJoinRequests() { return pendingJoinRequests; }
        public void setPendingJoinRequests(long pendingJoinRequests) { this.pendingJoinRequests = pendingJoinRequests; }
        public long getActiveProducts() { return activeProducts; }
        public void setActiveProducts(long activeProducts) { this.activeProducts = activeProducts; }
        public long getTotalOrders() { return totalOrders; }
        public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
        public long getPendingOrders() { return pendingOrders; }
        public void setPendingOrders(long pendingOrders) { this.pendingOrders = pendingOrders; }
        public long getOrdersInProduction() { return ordersInProduction; }
        public void setOrdersInProduction(long ordersInProduction) { this.ordersInProduction = ordersInProduction; }
        public long getCompletedOrders() { return completedOrders; }
        public void setCompletedOrders(long completedOrders) { this.completedOrders = completedOrders; }
        public long getPendingTasks() { return pendingTasks; }
        public void setPendingTasks(long pendingTasks) { this.pendingTasks = pendingTasks; }
        public BigDecimal getTotalRevenue() { return totalRevenue; }
        public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
        public BigDecimal getTotalExpenses() { return totalExpenses; }
        public void setTotalExpenses(BigDecimal totalExpenses) { this.totalExpenses = totalExpenses; }
        public BigDecimal getNetProfit() { return netProfit; }
        public void setNetProfit(BigDecimal netProfit) { this.netProfit = netProfit; }
        public long getUnreadNotifications() { return unreadNotifications; }
        public void setUnreadNotifications(long unreadNotifications) { this.unreadNotifications = unreadNotifications; }
    }
}
