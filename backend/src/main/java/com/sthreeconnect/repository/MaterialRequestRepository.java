package com.sthreeconnect.repository;

import com.sthreeconnect.entity.MaterialRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MaterialRequestRepository extends JpaRepository<MaterialRequest, Long> {
    List<MaterialRequest> findByRequestingGroupIdOrderByCreatedAtDesc(Long groupId);

    @Query("SELECT mr FROM MaterialRequest mr JOIN mr.material m WHERE m.group.id = :providerGroupId ORDER BY mr.createdAt DESC")
    List<MaterialRequest> findIncomingForProviderGroup(@Param("providerGroupId") Long providerGroupId);
}
