package com.sthreeconnect.controller;

import com.sthreeconnect.dto.CollaborationDtos.*;
import com.sthreeconnect.dto.DashboardDtos.ShgGroupResponse;
import com.sthreeconnect.entity.User;
import com.sthreeconnect.security.SecurityUtils;
import com.sthreeconnect.service.AuthService;
import com.sthreeconnect.service.CollaborationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class GroupController {

    private final AuthService authService;
    private final CollaborationService collaborationService;
    private final SecurityUtils securityUtils;

    public GroupController(AuthService authService,
                           CollaborationService collaborationService,
                           SecurityUtils securityUtils) {
        this.authService = authService;
        this.collaborationService = collaborationService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/groups")
    public List<ShgGroupResponse> listGroups() {
        return authService.listAllGroups();
    }

    @GetMapping("/groups/{id}")
    public ShgGroupResponse getGroup(@PathVariable Long id) {
        return authService.getGroupById(id);
    }

    @GetMapping("/groups/my/members")
    public List<MemberResponse> getGroupMembers() {
        User user = securityUtils.getCurrentUser();
        return collaborationService.getGroupMembers(user);
    }

    @GetMapping("/members")
    public List<MemberResponse> getLeaderGroupMembers() {
        User leader = securityUtils.getCurrentUser();
        return collaborationService.getGroupMembers(leader);
    }

    @PostMapping("/members")
    public ResponseEntity<MemberResponse> addMember(@Valid @RequestBody AddMemberRequest req) {
        User leader = securityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(collaborationService.addMemberByLeader(leader, req));
    }

    @PatchMapping("/members/{membershipId}")
    public MemberResponse updateMember(@PathVariable Long membershipId, @Valid @RequestBody UpdateMemberRequest req) {
        User leader = securityUtils.getCurrentUser();
        return collaborationService.updateMember(leader, membershipId, req);
    }

    @GetMapping("/announcements")
    public List<AnnouncementResponse> getAnnouncements() {
        User user = securityUtils.getCurrentUser();
        return collaborationService.getGroupAnnouncements(user);
    }

    @PostMapping("/announcements")
    public ResponseEntity<AnnouncementResponse> createAnnouncement(@Valid @RequestBody CreateAnnouncementRequest req) {
        User leader = securityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(collaborationService.createAnnouncement(leader, req));
    }
}
