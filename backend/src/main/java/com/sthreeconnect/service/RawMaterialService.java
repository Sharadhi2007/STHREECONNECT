package com.sthreeconnect.service;

import com.sthreeconnect.dto.MaterialDtos.*;
import com.sthreeconnect.entity.*;
import com.sthreeconnect.exception.BadRequestException;
import com.sthreeconnect.exception.ForbiddenException;
import com.sthreeconnect.exception.ResourceNotFoundException;
import com.sthreeconnect.repository.MaterialRequestRepository;
import com.sthreeconnect.repository.RawMaterialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class RawMaterialService {

    private final RawMaterialRepository materialRepository;
    private final MaterialRequestRepository requestRepository;
    private final GroupAccessService groupAccessService;
    private final NotificationService notificationService;

    public RawMaterialService(RawMaterialRepository materialRepository,
                              MaterialRequestRepository requestRepository,
                              GroupAccessService groupAccessService,
                              NotificationService notificationService) {
        this.materialRepository = materialRepository;
        this.requestRepository = requestRepository;
        this.groupAccessService = groupAccessService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<RawMaterialResponse> getAllMaterials() {
        return materialRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toMaterialResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RawMaterialResponse> getGroupMaterials(User user) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        return materialRepository.findByGroupIdOrderByCreatedAtDesc(group.getId())
                .stream()
                .map(this::toMaterialResponse)
                .toList();
    }

    @Transactional
    public RawMaterialResponse addMaterial(User user, RawMaterialRequest req) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        RawMaterial rm = new RawMaterial();
        rm.setGroup(group);
        rm.setAddedBy(user);
        rm.setName(req.getName().trim());
        rm.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        rm.setUnit(req.getUnit().trim());
        rm.setQuantity(req.getQuantity());
        rm.setListingType(req.getListingType());
        rm.setStatus(MaterialStatus.AVAILABLE);
        rm = materialRepository.save(rm);
        return toMaterialResponse(rm);
    }

    @Transactional
    public MaterialRequestResponse requestMaterial(User user, CreateMaterialRequestDto req) {
        ShgGroup requestingGroup = groupAccessService.requireApprovedGroup(user);
        RawMaterial material = materialRepository.findById(req.getMaterialId())
                .orElseThrow(() -> new ResourceNotFoundException("Raw material listing not found"));

        if (material.getGroup().getId().equals(requestingGroup.getId())) {
            throw new BadRequestException("You cannot request raw materials from your own SHG group");
        }
        if (material.getListingType() != MaterialListingType.SURPLUS) {
            throw new BadRequestException("Only SURPLUS raw materials can be requested");
        }
        if (material.getStatus() == MaterialStatus.FULFILLED || material.getStatus() == MaterialStatus.REJECTED) {
            throw new BadRequestException("This raw material listing is no longer available");
        }
        if (req.getRequestedQuantity().compareTo(material.getQuantity()) > 0) {
            throw new BadRequestException("Requested quantity exceeds available quantity (" + material.getQuantity() + " " + material.getUnit() + ")");
        }

        MaterialRequest mr = new MaterialRequest();
        mr.setMaterial(material);
        mr.setRequestingGroup(requestingGroup);
        mr.setRequestedBy(user);
        mr.setRequestedQuantity(req.getRequestedQuantity());
        mr.setStatus(MaterialStatus.REQUESTED);
        mr.setNotes(req.getNotes() != null ? req.getNotes().trim() : null);
        mr = requestRepository.save(mr);

        if (material.getStatus() == MaterialStatus.AVAILABLE) {
            material.setStatus(MaterialStatus.REQUESTED);
            materialRepository.save(material);
        }

        notificationService.notify(
                material.getGroup().getLeader(),
                "Raw Material Request",
                requestingGroup.getName() + " requested " + req.getRequestedQuantity() + " " + material.getUnit() + " of " + material.getName() + ".",
                "MATERIAL"
        );

        return toRequestResponse(mr);
    }

    @Transactional(readOnly = true)
    public List<MaterialRequestResponse> getIncomingRequests(User user) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        return requestRepository.findIncomingForProviderGroup(group.getId())
                .stream()
                .map(this::toRequestResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MaterialRequestResponse> getOutgoingRequests(User user) {
        ShgGroup group = groupAccessService.requireApprovedGroup(user);
        return requestRepository.findByRequestingGroupIdOrderByCreatedAtDesc(group.getId())
                .stream()
                .map(this::toRequestResponse)
                .toList();
    }

    @Transactional
    public MaterialRequestResponse respondToRequest(User leader, Long requestId, MaterialStatus newStatus) {
        ShgGroup providerGroup = groupAccessService.requireLeaderGroup(leader);
        MaterialRequest mr = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Material request not found"));

        RawMaterial material = mr.getMaterial();
        if (!material.getGroup().getId().equals(providerGroup.getId())) {
            throw new ForbiddenException("You can only respond to requests for your own group's materials");
        }
        if (mr.getStatus() == MaterialStatus.FULFILLED || mr.getStatus() == MaterialStatus.REJECTED) {
            throw new BadRequestException("This request has already been " + mr.getStatus());
        }
        if (newStatus != MaterialStatus.APPROVED && newStatus != MaterialStatus.REJECTED && newStatus != MaterialStatus.FULFILLED) {
            throw new BadRequestException("Invalid status transition. Choose APPROVED, REJECTED, or FULFILLED");
        }

        if (newStatus == MaterialStatus.FULFILLED) {
            if (mr.getRequestedQuantity().compareTo(material.getQuantity()) > 0) {
                throw new BadRequestException("Not enough remaining material quantity to fulfill this request");
            }
            BigDecimal remaining = material.getQuantity().subtract(mr.getRequestedQuantity());
            material.setQuantity(remaining);
            material.setStatus(remaining.compareTo(BigDecimal.ZERO) <= 0 ? MaterialStatus.FULFILLED : MaterialStatus.AVAILABLE);
            materialRepository.save(material);
        } else if (newStatus == MaterialStatus.APPROVED) {
            material.setStatus(MaterialStatus.APPROVED);
            materialRepository.save(material);
        } else {
            material.setStatus(material.getQuantity().compareTo(BigDecimal.ZERO) > 0 ? MaterialStatus.AVAILABLE : MaterialStatus.REJECTED);
            materialRepository.save(material);
        }

        mr.setStatus(newStatus);
        mr.setRespondedBy(leader);
        mr = requestRepository.save(mr);

        notificationService.notify(
                mr.getRequestedBy(),
                "Material Request " + newStatus.name(),
                providerGroup.getName() + " marked your request for " + material.getName() + " as " + newStatus.name() + ".",
                "MATERIAL"
        );

        return toRequestResponse(mr);
    }

    private RawMaterialResponse toMaterialResponse(RawMaterial rm) {
        RawMaterialResponse dto = new RawMaterialResponse();
        dto.setId(rm.getId());
        dto.setGroupId(rm.getGroup().getId());
        dto.setGroupName(rm.getGroup().getName());
        dto.setGroupLocation(rm.getGroup().getLocation());
        dto.setAddedByName(rm.getAddedBy().getFullName());
        dto.setName(rm.getName());
        dto.setDescription(rm.getDescription());
        dto.setUnit(rm.getUnit());
        dto.setQuantity(rm.getQuantity());
        dto.setListingType(rm.getListingType());
        dto.setStatus(rm.getStatus());
        dto.setCreatedAt(rm.getCreatedAt());
        return dto;
    }

    private MaterialRequestResponse toRequestResponse(MaterialRequest mr) {
        MaterialRequestResponse dto = new MaterialRequestResponse();
        dto.setId(mr.getId());
        dto.setMaterialId(mr.getMaterial().getId());
        dto.setMaterialName(mr.getMaterial().getName());
        dto.setUnit(mr.getMaterial().getUnit());
        dto.setProviderGroupId(mr.getMaterial().getGroup().getId());
        dto.setProviderGroupName(mr.getMaterial().getGroup().getName());
        dto.setRequestingGroupId(mr.getRequestingGroup().getId());
        dto.setRequestingGroupName(mr.getRequestingGroup().getName());
        dto.setRequestedByName(mr.getRequestedBy().getFullName());
        dto.setRequestedQuantity(mr.getRequestedQuantity());
        dto.setStatus(mr.getStatus());
        dto.setNotes(mr.getNotes());
        dto.setCreatedAt(mr.getCreatedAt());
        return dto;
    }
}
