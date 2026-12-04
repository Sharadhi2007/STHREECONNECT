package com.sthreeconnect.controller;

import com.sthreeconnect.dto.OrderDtos.*;
import com.sthreeconnect.entity.User;
import com.sthreeconnect.security.SecurityUtils;
import com.sthreeconnect.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;
    private final SecurityUtils securityUtils;

    public OrderController(OrderService orderService, SecurityUtils securityUtils) {
        this.orderService = orderService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/orders")
    public ResponseEntity<List<OrderResponse>> placeOrders(@Valid @RequestBody PlaceOrderRequest req) {
        User customer = securityUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrdersFromCart(customer, req));
    }

    @GetMapping("/orders/my")
    public List<OrderResponse> getCustomerOrders() {
        User customer = securityUtils.getCurrentUser();
        return orderService.getCustomerOrders(customer);
    }

    @GetMapping("/orders/group")
    public List<OrderResponse> getGroupOrders() {
        User leader = securityUtils.getCurrentUser();
        return orderService.getGroupOrders(leader);
    }

    @GetMapping("/orders/{id}")
    public OrderResponse getOrderDetails(@PathVariable Long id) {
        User user = securityUtils.getCurrentUser();
        return orderService.getOrderDetails(user, id);
    }

    @PostMapping("/orders/{id}/cancel")
    public OrderResponse cancelOrder(@PathVariable Long id) {
        User customer = securityUtils.getCurrentUser();
        return orderService.cancelCustomerOrder(customer, id);
    }

    @PatchMapping("/orders/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateOrderStatusRequest req) {
        User leader = securityUtils.getCurrentUser();
        return orderService.updateOrderStatus(leader, id, req.getStatus());
    }

    @PostMapping("/orders/{id}/allocations")
    public OrderResponse allocateOrder(@PathVariable Long id, @Valid @RequestBody AllocateOrderRequest req) {
        User leader = securityUtils.getCurrentUser();
        return orderService.allocateOrder(leader, id, req);
    }

    @DeleteMapping("/allocations/{allocationId}")
    public Map<String, String> deleteAllocation(@PathVariable Long allocationId) {
        User leader = securityUtils.getCurrentUser();
        orderService.deleteAllocation(leader, allocationId);
        return Map.of("message", "Allocation removed");
    }

    @GetMapping("/allocations/my")
    public List<OrderAllocationResponse> getMyAllocations() {
        User member = securityUtils.getCurrentUser();
        return orderService.getMyAllocations(member);
    }

    @PatchMapping("/allocations/{allocationId}/progress")
    public OrderAllocationResponse updateAllocationProgress(@PathVariable Long allocationId,
                                                            @Valid @RequestBody UpdateAllocationProgressRequest req) {
        User member = securityUtils.getCurrentUser();
        return orderService.updateAllocationProgress(member, allocationId, req);
    }
}
