package com.sthreeconnect.repository;

import com.sthreeconnect.entity.GroupMember;
import com.sthreeconnect.entity.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {
    Optional<GroupMember> findByUserId(Long userId);
    List<GroupMember> findByGroupIdOrderByCreatedAtDesc(Long groupId);
    List<GroupMember> findByGroupIdAndStatusOrderByCreatedAtDesc(Long groupId, MembershipStatus status);
    long countByGroupIdAndStatus(Long groupId, MembershipStatus status);
}
