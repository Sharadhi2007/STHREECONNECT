package com.sthreeconnect.repository;

import com.sthreeconnect.entity.ShgGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ShgGroupRepository extends JpaRepository<ShgGroup, Long> {
    Optional<ShgGroup> findByLeaderId(Long leaderId);
    Optional<ShgGroup> findByRegistrationCodeIgnoreCase(String registrationCode);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByRegistrationCodeIgnoreCase(String registrationCode);
}
