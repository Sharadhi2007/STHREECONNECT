package com.sthreeconnect.service;

import com.sthreeconnect.entity.*;
import com.sthreeconnect.exception.ForbiddenException;
import com.sthreeconnect.exception.ResourceNotFoundException;
import com.sthreeconnect.repository.GroupMemberRepository;
import com.sthreeconnect.repository.ShgGroupRepository;
import org.springframework.stereotype.Component;

@Component
public class GroupAccessService {

    private final ShgGroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;

    public GroupAccessService(ShgGroupRepository groupRepository, GroupMemberRepository memberRepository) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
    }

    public ShgGroup requireLeaderGroup(User user) {
        if (user.getRole() != Role.GROUP_LEADER) {
            throw new ForbiddenException("Only a Group Leader can perform this action");
        }
        return groupRepository.findByLeaderId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No SHG group found for this leader"));
    }

    public ShgGroup requireApprovedGroup(User user) {
        if (user.getRole() == Role.GROUP_LEADER) {
            return groupRepository.findByLeaderId(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("No SHG group found for this leader"));
        }
        if (user.getRole() == Role.SHG_MEMBER) {
            GroupMember gm = memberRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ForbiddenException("You are not associated with any SHG group"));
            if (gm.getStatus() != MembershipStatus.APPROVED) {
                throw new ForbiddenException("Your group membership is currently " + gm.getStatus() + ". Approval by Group Leader is required.");
            }
            return gm.getGroup();
        }
        throw new ForbiddenException("Only SHG members or leaders belong to an SHG group");
    }

    public GroupMember findMembershipOrNull(User user) {
        return memberRepository.findByUserId(user.getId()).orElse(null);
    }
}
