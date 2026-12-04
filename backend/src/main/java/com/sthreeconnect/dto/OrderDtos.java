package com.sthreeconnect.dto;

import com.sthreeconnect.entity.OrderStatus;
import com.sthreeconnect.entity.TaskStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderDtos {

    public static class PlaceOrderRequest {
        @NotBlank(message = "Shipping address is required")
        @Size(max = 300, message = "Shipping address must be at most 300 characters")
        private String shippingAddress;

        @NotBlank(message = "Contact phone is required")
        @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "Please enter a valid contact phone number")
        private String contactPhone;

        @Size(max = 500, message = "Notes must be at most 500 characters")
        private String notes;

        public String getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
        public String getContactPhone() { return contactPhone; }
        public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class UpdateOrderStatusRequest {
        @NotNull(message = "Order status is required")
        private OrderStatus status;

        public OrderStatus getStatus() { return status; }
        public void setStatus(OrderStatus status) { this.status = status; }
    }

    public static class AllocationItemInput {
        @NotNull(message = "Order item ID is required")
        private Long orderItemId;

        @NotNull(message = "Member ID is required")
        private Long memberId;

        @NotNull(message = "Assigned quantity is required")
        @Min(value = 1, message = "Assigned quantity must be at least 1")
        private Integer assignedQuantity;

        private String notes;

        public Long getOrderItemId() { return orderItemId; }
        public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }
        public Long getMemberId() { return memberId; }
        public void setMemberId(Long memberId) { this.memberId = memberId; }
        public Integer getAssignedQuantity() { return assignedQuantity; }
        public void setAssignedQuantity(Integer assignedQuantity) { this.assignedQuantity = assignedQuantity; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class AllocateOrderRequest {
        @NotEmpty(message = "At least one member allocation is required")
        @Valid
        private List<AllocationItemInput> allocations;

        public List<AllocationItemInput> getAllocations() { return allocations; }
        public void setAllocations(List<AllocationItemInput> allocations) { this.allocations = allocations; }
    }

    public static class UpdateAllocationProgressRequest {
        @NotNull(message = "Completed quantity is required")
        @Min(value = 0, message = "Completed quantity cannot be negative")
        private Integer completedQuantity;

        private String notes;

        public Integer getCompletedQuantity() { return completedQuantity; }
        public void setCompletedQuantity(Integer completedQuantity) { this.completedQuantity = completedQuantity; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class OrderItemResponse {
        private Long id;
        private Long productId;
        private String productName;
        private Integer quantity;
        private Integer allocatedQuantity;
        private Integer completedQuantity;
        private BigDecimal unitPrice;
        private BigDecimal subtotal;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public Integer getAllocatedQuantity() { return allocatedQuantity; }
        public void setAllocatedQuantity(Integer allocatedQuantity) { this.allocatedQuantity = allocatedQuantity; }
        public Integer getCompletedQuantity() { return completedQuantity; }
        public void setCompletedQuantity(Integer completedQuantity) { this.completedQuantity = completedQuantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    }

    public static class OrderAllocationResponse {
        private Long id;
        private Long orderId;
        private String orderNumber;
        private Long orderItemId;
        private String productName;
        private Long memberId;
        private String memberName;
        private Integer assignedQuantity;
        private Integer completedQuantity;
        private Integer pendingQuantity;
        private TaskStatus status;
        private String notes;
        private LocalDateTime updatedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public Long getOrderItemId() { return orderItemId; }
        public void setOrderItemId(Long orderItemId) { this.orderItemId = orderItemId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public Long getMemberId() { return memberId; }
        public void setMemberId(Long memberId) { this.memberId = memberId; }
        public String getMemberName() { return memberName; }
        public void setMemberName(String memberName) { this.memberName = memberName; }
        public Integer getAssignedQuantity() { return assignedQuantity; }
        public void setAssignedQuantity(Integer assignedQuantity) { this.assignedQuantity = assignedQuantity; }
        public Integer getCompletedQuantity() { return completedQuantity; }
        public void setCompletedQuantity(Integer completedQuantity) { this.completedQuantity = completedQuantity; }
        public Integer getPendingQuantity() { return pendingQuantity; }
        public void setPendingQuantity(Integer pendingQuantity) { this.pendingQuantity = pendingQuantity; }
        public TaskStatus getStatus() { return status; }
        public void setStatus(TaskStatus status) { this.status = status; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class OrderResponse {
        private Long id;
        private String orderNumber;
        private Long customerId;
        private String customerName;
        private Long groupId;
        private String groupName;
        private BigDecimal totalAmount;
        private OrderStatus status;
        private String shippingAddress;
        private String contactPhone;
        private String notes;
        private Integer totalQuantity;
        private Integer allocatedQuantity;
        private Integer completedQuantity;
        private Double completionPercentage;
        private List<OrderItemResponse> items;
        private List<OrderAllocationResponse> allocations;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getOrderNumber() { return orderNumber; }
        public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
        public Long getCustomerId() { return customerId; }
        public void setCustomerId(Long customerId) { this.customerId = customerId; }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String customerName) { this.customerName = customerName; }
        public Long getGroupId() { return groupId; }
        public void setGroupId(Long groupId) { this.groupId = groupId; }
        public String getGroupName() { return groupName; }
        public void setGroupName(String groupName) { this.groupName = groupName; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public OrderStatus getStatus() { return status; }
        public void setStatus(OrderStatus status) { this.status = status; }
        public String getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
        public String getContactPhone() { return contactPhone; }
        public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public Integer getTotalQuantity() { return totalQuantity; }
        public void setTotalQuantity(Integer totalQuantity) { this.totalQuantity = totalQuantity; }
        public Integer getAllocatedQuantity() { return allocatedQuantity; }
        public void setAllocatedQuantity(Integer allocatedQuantity) { this.allocatedQuantity = allocatedQuantity; }
        public Integer getCompletedQuantity() { return completedQuantity; }
        public void setCompletedQuantity(Integer completedQuantity) { this.completedQuantity = completedQuantity; }
        public Double getCompletionPercentage() { return completionPercentage; }
        public void setCompletionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; }
        public List<OrderItemResponse> getItems() { return items; }
        public void setItems(List<OrderItemResponse> items) { this.items = items; }
        public List<OrderAllocationResponse> getAllocations() { return allocations; }
        public void setAllocations(List<OrderAllocationResponse> allocations) { this.allocations = allocations; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }
}
