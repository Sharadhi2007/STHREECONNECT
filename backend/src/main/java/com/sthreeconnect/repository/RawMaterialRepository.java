package com.sthreeconnect.repository;

import com.sthreeconnect.entity.MaterialListingType;
import com.sthreeconnect.entity.MaterialStatus;
import com.sthreeconnect.entity.RawMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RawMaterialRepository extends JpaRepository<RawMaterial, Long> {
    List<RawMaterial> findAllByOrderByCreatedAtDesc();
    List<RawMaterial> findByGroupIdOrderByCreatedAtDesc(Long groupId);
    List<RawMaterial> findByListingTypeAndStatusOrderByCreatedAtDesc(MaterialListingType listingType, MaterialStatus status);
}
