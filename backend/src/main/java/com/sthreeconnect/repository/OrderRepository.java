package com.sthreeconnect.repository;

import com.sthreeconnect.entity.Order;
import com.sthreeconnect.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);
    List<Order> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Order> findByGroupIdOrderByCreatedAtDesc(Long groupId);
    List<Order> findByGroupIdAndStatusOrderByCreatedAtDesc(Long groupId, OrderStatus status);
    long countByGroupId(Long groupId);
    long countByGroupIdAndStatus(Long groupId, OrderStatus status);
}
