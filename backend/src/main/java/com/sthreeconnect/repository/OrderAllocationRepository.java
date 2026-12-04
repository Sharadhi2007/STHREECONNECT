package com.sthreeconnect.repository;

import com.sthreeconnect.entity.OrderAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface OrderAllocationRepository extends JpaRepository<OrderAllocation, Long> {
    List<OrderAllocation> findByOrderIdOrderByCreatedAtAsc(Long orderId);
    List<OrderAllocation> findByMemberIdOrderByCreatedAtDesc(Long memberId);

    @Query("SELECT COALESCE(SUM(a.assignedQuantity), 0) FROM OrderAllocation a WHERE a.orderItem.id = :orderItemId")
    Integer sumAssignedQuantityByOrderItemId(@Param("orderItemId") Long orderItemId);

    @Query("SELECT COALESCE(SUM(a.completedQuantity), 0) FROM OrderAllocation a WHERE a.order.id = :orderId")
    Integer sumCompletedQuantityByOrderId(@Param("orderId") Long orderId);

    @Query("SELECT COALESCE(SUM(a.assignedQuantity), 0) FROM OrderAllocation a WHERE a.order.id = :orderId")
    Integer sumAssignedQuantityByOrderId(@Param("orderId") Long orderId);
}
