package com.sthreeconnect.repository;

import com.sthreeconnect.entity.GroupAnnouncement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GroupAnnouncementRepository extends JpaRepository<GroupAnnouncement, Long> {
    List<GroupAnnouncement> findTop20ByGroupIdOrderByCreatedAtDesc(Long groupId);
}
