package com.sthreeconnect.controller;

import com.sthreeconnect.dto.MaterialDtos.*;
import com.sthreeconnect.entity.User;
import com.sthreeconnect.security.SecurityUtils;
import com.sthreeconnect.service.RawMaterialService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/materials")
public class RawMaterialController {

    private final RawMaterialService rawMaterialService;
    private final SecurityUtils securityUtils;

    public RawMaterialController(RawMaterialService rawMaterialService, SecurityUtils securityUtils) {
        this.rawMaterialService = rawMaterialService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public List<RawMaterialResponse> getAllMaterials() {
        return rawMaterialService.getAllMaterials();
    }

    @GetMapping("/my-group")
    public List<RawMaterialResponse> getMyGroupMaterials() {
        User user = securityUtils.getCurrentUser();
        return rawMaterialService.getGroupMaterials(user);
    }

    @PostMapping
    public ResponseEntity<RawMaterialResponse> addMaterial(@Valid @RequestBody RawMaterialRequest req) {
        User user = securityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(rawMaterialService.addMaterial(user, req));
    }

    @PostMapping("/requests")
    public ResponseEntity<MaterialRequestResponse> requestMaterial(@Valid @RequestBody CreateMaterialRequestDto req) {
        User user = securityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(rawMaterialService.requestMaterial(user, req));
    }

    @GetMapping("/requests/incoming")
    public List<MaterialRequestResponse> getIncomingRequests() {
        User user = securityUtils.getCurrentUser();
        return rawMaterialService.getIncomingRequests(user);
    }

    @GetMapping("/requests/outgoing")
    public List<MaterialRequestResponse> getOutgoingRequests() {
        User user = securityUtils.getCurrentUser();
        return rawMaterialService.getOutgoingRequests(user);
    }

    @PatchMapping("/requests/{requestId}/respond")
    public MaterialRequestResponse respondToRequest(@PathVariable Long requestId,
                                                    @Valid @RequestBody RespondMaterialRequestDto req) {
        User leader = securityUtils.getCurrentUser();
        return rawMaterialService.respondToRequest(leader, requestId, req.getStatus());
    }
}
