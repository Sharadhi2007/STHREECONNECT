package com.sthreeconnect.dto;

import com.sthreeconnect.entity.MaterialListingType;
import com.sthreeconnect.entity.MaterialStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MaterialDtos {

    public static class RawMaterialRequest {
        @NotBlank(message = "Material name is required")
        @Size(max = 150)
        private String name;

        @Size(max = 400)
        private String description;

        @NotBlank(message = "Unit is required (e.g., kg, meters, bundles)")
        @Size(max = 40)
        private String unit;

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.01", message = "Quantity must be positive")
        private BigDecimal quantity;

        @NotNull(message = "Listing type is required")
        private MaterialListingType listingType = MaterialListingType.SURPLUS;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
        public BigDecimal getQuantity() { return quantity; }
        public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
        public MaterialListingType getListingType() { return listingType; }
        public void setListingType(MaterialListingType listingType) { this.listingType = listingType; }
    }

    public static class RawMaterialResponse {
        private Long id;
        private Long groupId;
        private String groupName;
        private String groupLocation;
        private String addedByName;
        private String name;
        private String description;
        private String unit;
        private BigDecimal quantity;
        private MaterialListingType listingType;
        private MaterialStatus status;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getGroupId() { return groupId; }
        public void setGroupId(Long groupId) { this.groupId = groupId; }
        public String getGroupName() { return groupName; }
        public void setGroupName(String groupName) { this.groupName = groupName; }
        public String getGroupLocation() { return groupLocation; }
        public void setGroupLocation(String groupLocation) { this.groupLocation = groupLocation; }
        public String getAddedByName() { return addedByName; }
        public void setAddedByName(String addedByName) { this.addedByName = addedByName; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
        public BigDecimal getQuantity() { return quantity; }
        public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
        public MaterialListingType getListingType() { return listingType; }
        public void setListingType(MaterialListingType listingType) { this.listingType = listingType; }
        public MaterialStatus getStatus() { return status; }
        public void setStatus(MaterialStatus status) { this.status = status; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class CreateMaterialRequestDto {
        @NotNull(message = "Material ID is required")
        private Long materialId;

        @NotNull(message = "Requested quantity is required")
        @DecimalMin(value = "0.01", message = "Requested quantity must be positive")
        private BigDecimal requestedQuantity;

        @Size(max = 400)
        private String notes;

        public Long getMaterialId() { return materialId; }
        public void setMaterialId(Long materialId) { this.materialId = materialId; }
        public BigDecimal getRequestedQuantity() { return requestedQuantity; }
        public void setRequestedQuantity(BigDecimal requestedQuantity) { this.requestedQuantity = requestedQuantity; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class RespondMaterialRequestDto {
        @NotNull(message = "Status is required")
        private MaterialStatus status;

        public MaterialStatus getStatus() { return status; }
        public void setStatus(MaterialStatus status) { this.status = status; }
    }

    public static class MaterialRequestResponse {
        private Long id;
        private Long materialId;
        private String materialName;
        private String unit;
        private Long providerGroupId;
        private String providerGroupName;
        private Long requestingGroupId;
        private String requestingGroupName;
        private String requestedByName;
        private BigDecimal requestedQuantity;
        private MaterialStatus status;
        private String notes;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getMaterialId() { return materialId; }
        public void setMaterialId(Long materialId) { this.materialId = materialId; }
        public String getMaterialName() { return materialName; }
        public void setMaterialName(String materialName) { this.materialName = materialName; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
        public Long getProviderGroupId() { return providerGroupId; }
        public void setProviderGroupId(Long providerGroupId) { this.providerGroupId = providerGroupId; }
        public String getProviderGroupName() { return providerGroupName; }
        public void setProviderGroupName(String providerGroupName) { this.providerGroupName = providerGroupName; }
        public Long getRequestingGroupId() { return requestingGroupId; }
        public void setRequestingGroupId(Long requestingGroupId) { this.requestingGroupId = requestingGroupId; }
        public String getRequestingGroupName() { return requestingGroupName; }
        public void setRequestingGroupName(String requestingGroupName) { this.requestingGroupName = requestingGroupName; }
        public String getRequestedByName() { return requestedByName; }
        public void setRequestedByName(String requestedByName) { this.requestedByName = requestedByName; }
        public BigDecimal getRequestedQuantity() { return requestedQuantity; }
        public void setRequestedQuantity(BigDecimal requestedQuantity) { this.requestedQuantity = requestedQuantity; }
        public MaterialStatus getStatus() { return status; }
        public void setStatus(MaterialStatus status) { this.status = status; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
