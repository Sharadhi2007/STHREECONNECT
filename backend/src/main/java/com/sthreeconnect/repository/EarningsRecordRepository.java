package com.sthreeconnect.repository;

import com.sthreeconnect.entity.EarningsRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface EarningsRecordRepository extends JpaRepository<EarningsRecord, Long> {
    List<EarningsRecord> findByGroupIdOrderByRecordedDateDescCreatedAtDesc(Long groupId);
    List<EarningsRecord> findByGroupIdAndRecordedDateBetweenOrderByRecordedDateDesc(Long groupId, LocalDate start, LocalDate end);
    boolean existsByOrderId(Long orderId);
}
