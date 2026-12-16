package com.sthreeconnect.service;

import com.sthreeconnect.dto.OrderDtos.*;
import com.sthreeconnect.entity.*;
import com.sthreeconnect.exception.BadRequestException;
import com.sthreeconnect.exception.ForbiddenException;
import com.sthreeconnect.exception.ResourceNotFoundException;
import com.sthreeconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderAllocationRepository allocationRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final EarningsRecordRepository earningsRecordRepository;
    private final GroupAccessService groupAccessService;
    private final NotificationService notificationService;

    public OrderService(OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        OrderAllocationRepository allocationRepository,
                        CartRepository cartRepository,
                        ProductRepository productRepository,
                        GroupMemberRepository groupMemberRepository,
                        UserRepository userRepository,
                        EarningsRecordRepository earningsRecordRepository,
                        GroupAccessService groupAccessService,
                        NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.allocationRepository = allocationRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.userRepository = userRepository;
        this.earningsRecordRepository = earningsRecordRepository;
        this.groupAccessService = groupAccessService;
        this.notificationService = notificationService;
    }

    @Transactional
    public List<OrderResponse> placeOrdersFromCart(User customer, PlaceOrderRequest req) {
        Cart cart = cartRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new BadRequestException("Your cart is empty"));

        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Your cart is empty");
        }

        // Validate stock and group items by SHG group so each SHG manages its own order cleanly
        Map<Long, List<CartItem>> itemsByGroup = new LinkedHashMap<>();
        for (CartItem ci : cart.getItems()) {
            Product product = ci.getProduct();
            if (!Boolean.TRUE.equals(product.getIsAvailable()) || product.getAvailableQuantity() < ci.getQuantity()) {
                throw new BadRequestException("Insufficient stock for '" + product.getName() + "' (available: " + product.getAvailableQuantity() + ")");
            }
            itemsByGroup.computeIfAbsent(product.getGroup().getId(), k -> new ArrayList<>()).add(ci);
        }

        List<OrderResponse> createdOrders = new ArrayList<>();
        for (List<CartItem> groupItems : itemsByGroup.values()) {
            ShgGroup group = groupItems.get(0).getProduct().getGroup();

            Order order = new Order();
            order.setOrderNumber("ORD-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
            order.setCustomer(customer);
            order.setGroup(group);
            order.setStatus(OrderStatus.NEW_ORDER);
            order.setShippingAddress(req.getShippingAddress().trim());
            order.setContactPhone(req.getContactPhone().trim());
            order.setNotes(req.getNotes() != null ? req.getNotes().trim() : null);

            BigDecimal total = BigDecimal.ZERO;
            for (CartItem ci : groupItems) {
                Product p = ci.getProduct();
                int newQty = p.getAvailableQuantity() - ci.getQuantity();
                p.setAvailableQuantity(newQty);
                if (newQty == 0) {
                    p.setIsAvailable(false);
                }
                productRepository.save(p);

                BigDecimal subtotal = p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()));
                total = total.add(subtotal);

                OrderItem oi = new OrderItem();
                oi.setOrder(order);
                oi.setProduct(p);
                oi.setProductName(p.getName());
                oi.setQuantity(ci.getQuantity());
                oi.setUnitPrice(p.getPrice());
                oi.setSubtotal(subtotal);
                order.getItems().add(oi);
            }
            order.setTotalAmount(total);
            order = orderRepository.save(order);

            notificationService.notify(
                    group.getLeader(),
                    "New Customer Order " + order.getOrderNumber(),
                    customer.getFullName() + " placed an order worth INR " + total + " with " + group.getName() + ".",
                    "ORDER"
            );

            createdOrders.add(toOrderResponse(order));
        }

        cart.getItems().clear();
        cartRepository.save(cart);

        return createdOrders;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getCustomerOrders(User customer) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(this::toOrderResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getGroupOrders(User leader) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        return orderRepository.findByGroupIdOrderByCreatedAtDesc(group.getId())
                .stream()
                .map(this::toOrderResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderDetails(User user, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (user.getRole() == Role.CUSTOMER) {
            if (!order.getCustomer().getId().equals(user.getId())) {
                throw new ForbiddenException("You can only view your own orders");
            }
        } else {
            ShgGroup group = groupAccessService.requireApprovedGroup(user);
            if (!order.getGroup().getId().equals(group.getId())) {
                throw new ForbiddenException("This order belongs to another SHG group");
            }
        }
        return toOrderResponse(order);
    }

    @Transactional
    public OrderResponse cancelCustomerOrder(User customer, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw new ForbiddenException("You can only cancel your own orders");
        }
        if (order.getStatus() != OrderStatus.NEW_ORDER && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BadRequestException("Order cannot be cancelled once production has started (current status: " + order.getStatus() + ")");
        }

        restoreOrderStock(order);
        order.setStatus(OrderStatus.CANCELLED);
        order = orderRepository.save(order);

        notificationService.notify(
                order.getGroup().getLeader(),
                "Order Cancelled: " + order.getOrderNumber(),
                customer.getFullName() + " cancelled order " + order.getOrderNumber() + ".",
                "WARNING"
        );
        return toOrderResponse(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(User leader, Long orderId, OrderStatus newStatus) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getGroup().getId().equals(group.getId())) {
            throw new ForbiddenException("You cannot update orders from another SHG group");
        }
        if (order.getStatus() == OrderStatus.NEW_ORDER) {
    throw new BadRequestException(
            "This order must be paid and confirmed before production can begin."
    );
}

if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.COMPLETED) {
    throw new BadRequestException(
            "Cannot change status of a " + order.getStatus() + " order"
    );
}

        if (newStatus == OrderStatus.CANCELLED) {
            restoreOrderStock(order);
        }

        if (newStatus == OrderStatus.READY_FOR_DELIVERY || newStatus == OrderStatus.COMPLETED) {
            validateProductionCompletionForOrder(order, newStatus);
        }

        order.setStatus(newStatus);
        order = orderRepository.save(order);

        if (newStatus == OrderStatus.COMPLETED && !earningsRecordRepository.existsByOrderId(order.getId())) {
            EarningsRecord record = new EarningsRecord();
            record.setGroup(group);
            record.setOrder(order);
            record.setDescription("Order " + order.getOrderNumber() + " completed");
            record.setAmount(order.getTotalAmount());
            record.setRecordedDate(LocalDate.now());
            earningsRecordRepository.save(record);
        }

        notificationService.notify(
                order.getCustomer(),
                "Order " + order.getOrderNumber() + " Updated",
                "Your order status is now " + newStatus.name().replace('_', ' ') + ".",
                "ORDER"
        );

        return toOrderResponse(order);
    }

    private void validateProductionCompletionForOrder(Order order, OrderStatus targetStatus) {
        List<OrderAllocation> allocations = allocationRepository.findByOrderIdOrderByCreatedAtAsc(order.getId());
        int totalOrderQty = order.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
        int totalCompletedQty = allocations.stream().mapToInt(OrderAllocation::getCompletedQuantity).sum();

        if (!allocations.isEmpty() && totalCompletedQty < totalOrderQty) {
            throw new BadRequestException(
                    "Cannot mark order as " + targetStatus.name().replace('_', ' ')
                    + " until collaborative production is 100% complete ("
                    + totalCompletedQty + " / " + totalOrderQty + " units completed)."
            );
        }

        if (targetStatus == OrderStatus.COMPLETED && order.getStatus() == OrderStatus.NEW_ORDER) {
            throw new BadRequestException("Please confirm and process the order before marking it Completed");
        }
    }

    private void restoreOrderStock(Order order) {
        for (OrderItem oi : order.getItems()) {
            Product p = oi.getProduct();
            p.setAvailableQuantity(p.getAvailableQuantity() + oi.getQuantity());
            p.setIsAvailable(true);
            productRepository.save(p);
        }
    }

    @Transactional
    public OrderResponse allocateOrder(User leader, Long orderId, AllocateOrderRequest req) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!order.getGroup().getId().equals(group.getId())) {
            throw new ForbiddenException("You can only allocate orders for your own SHG group");
        }
        if (order.getStatus() != OrderStatus.CONFIRMED) {
    throw new BadRequestException(
            "Only paid and confirmed orders can be allocated. Current status: "
                    + order.getStatus()
    );
}
        // Accumulate proposed allocations per order item to validate against order item quantity
        Map<Long, Integer> pendingAddPerItem = new HashMap<>();
        for (AllocationItemInput input : req.getAllocations()) {
            OrderItem item = orderItemRepository.findById(input.getOrderItemId())
                    .orElseThrow(() -> new ResourceNotFoundException("Order item not found: " + input.getOrderItemId()));
            if (!item.getOrder().getId().equals(order.getId())) {
                throw new BadRequestException("Order item does not belong to order " + order.getOrderNumber());
            }

            User member = userRepository.findById(input.getMemberId())
                    .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
            GroupMember membership = groupMemberRepository.findByUserId(member.getId())
                    .orElseThrow(() -> new BadRequestException(member.getFullName() + " is not a member of any group"));
            if (!membership.getGroup().getId().equals(group.getId()) || membership.getStatus() != MembershipStatus.APPROVED) {
                throw new BadRequestException(member.getFullName() + " is not an approved member of your SHG group");
            }

            int alreadyAssigned = Optional.ofNullable(allocationRepository.sumAssignedQuantityByOrderItemId(item.getId())).orElse(0);
            int addedSoFar = pendingAddPerItem.getOrDefault(item.getId(), 0) + input.getAssignedQuantity();
            if (alreadyAssigned + addedSoFar > item.getQuantity()) {
                int remaining = item.getQuantity() - alreadyAssigned;
                throw new BadRequestException("Total allocated quantity for '" + item.getProductName()
                        + "' cannot exceed ordered quantity (" + item.getQuantity() + "). Remaining allocatable: " + Math.max(0, remaining));
            }
            pendingAddPerItem.put(item.getId(), addedSoFar);
        }

        Set<User> notifiedMembers = new HashSet<>();
        for (AllocationItemInput input : req.getAllocations()) {
            OrderItem item = orderItemRepository.findById(input.getOrderItemId()).orElseThrow();
            User member = userRepository.findById(input.getMemberId()).orElseThrow();

            OrderAllocation allocation = new OrderAllocation();
            allocation.setOrder(order);
            allocation.setOrderItem(item);
            allocation.setMember(member);
            allocation.setAssignedBy(leader);
            allocation.setAssignedQuantity(input.getAssignedQuantity());
            allocation.setCompletedQuantity(0);
            allocation.setStatus(TaskStatus.ASSIGNED);
            allocation.setNotes(input.getNotes() != null ? input.getNotes().trim() : null);
            allocationRepository.save(allocation);

            if (notifiedMembers.add(member)) {
                notificationService.notify(
                        member,
                        "New Order Allocation: " + order.getOrderNumber(),
                        "You were assigned " + input.getAssignedQuantity() + " units of " + item.getProductName() + ".",
                        "ALLOCATION"
                );
            }
        }

        if (order.getStatus() == OrderStatus.NEW_ORDER || order.getStatus() == OrderStatus.CONFIRMED) {
            order.setStatus(OrderStatus.IN_PRODUCTION);
            orderRepository.save(order);
        }

        return toOrderResponse(orderRepository.findById(order.getId()).orElse(order));
    }

    @Transactional
    public void deleteAllocation(User leader, Long allocationId) {
        ShgGroup group = groupAccessService.requireLeaderGroup(leader);
        OrderAllocation allocation = allocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found"));
        if (!allocation.getOrder().getGroup().getId().equals(group.getId())) {
            throw new ForbiddenException("Cannot delete allocation from another SHG group");
        }
        if (allocation.getCompletedQuantity() > 0) {
            throw new BadRequestException("Cannot remove an allocation that already has completed units");
        }
        allocationRepository.delete(allocation);
    }

    @Transactional(readOnly = true)
    public List<OrderAllocationResponse> getMyAllocations(User user) {
        return allocationRepository.findByMemberIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toAllocationResponse)
                .toList();
    }

    @Transactional
    public OrderAllocationResponse updateAllocationProgress(User member, Long allocationId, UpdateAllocationProgressRequest req) {
        OrderAllocation allocation = allocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Order allocation not found"));

        if (!allocation.getMember().getId().equals(member.getId())) {
            throw new ForbiddenException("You can only update progress for your own allocations");
        }
        Order order = allocation.getOrder();
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.COMPLETED) {
            throw new BadRequestException("Cannot update progress on a " + order.getStatus() + " order");
        }
        if (req.getCompletedQuantity() > allocation.getAssignedQuantity()) {
            throw new BadRequestException("Completed quantity (" + req.getCompletedQuantity()
                    + ") cannot exceed assigned quantity (" + allocation.getAssignedQuantity() + ")");
        }

        allocation.setCompletedQuantity(req.getCompletedQuantity());
        if (req.getNotes() != null) {
            allocation.setNotes(req.getNotes().trim());
        }

        if (req.getCompletedQuantity() == 0) {
            allocation.setStatus(TaskStatus.ASSIGNED);
        } else if (req.getCompletedQuantity() < allocation.getAssignedQuantity()) {
            allocation.setStatus(TaskStatus.IN_PROGRESS);
        } else {
            allocation.setStatus(TaskStatus.COMPLETED);
        }
        allocation = allocationRepository.save(allocation);

        int totalOrderQty = order.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
        int totalCompletedQty = Optional.ofNullable(allocationRepository.sumCompletedQuantityByOrderId(order.getId())).orElse(0);
        int pct = totalOrderQty > 0 ? (int) Math.round((totalCompletedQty * 100.0) / totalOrderQty) : 0;

        notificationService.notify(
                order.getGroup().getLeader(),
                "Production Update on " + order.getOrderNumber(),
                member.getFullName() + " updated " + allocation.getOrderItem().getProductName()
                        + " (" + allocation.getCompletedQuantity() + "/" + allocation.getAssignedQuantity()
                        + "). Overall order completion: " + pct + "%.",
                "PRODUCTION"
        );

        return toAllocationResponse(allocation);
    }

    private OrderAllocationResponse toAllocationResponse(OrderAllocation a) {
        OrderAllocationResponse dto = new OrderAllocationResponse();
        dto.setId(a.getId());
        dto.setOrderId(a.getOrder().getId());
        dto.setOrderNumber(a.getOrder().getOrderNumber());
        dto.setOrderItemId(a.getOrderItem().getId());
        dto.setProductName(a.getOrderItem().getProductName());
        dto.setMemberId(a.getMember().getId());
        dto.setMemberName(a.getMember().getFullName());
        dto.setAssignedQuantity(a.getAssignedQuantity());
        dto.setCompletedQuantity(a.getCompletedQuantity());
        dto.setPendingQuantity(a.getAssignedQuantity() - a.getCompletedQuantity());
        dto.setStatus(a.getStatus());
        dto.setNotes(a.getNotes());
        dto.setUpdatedAt(a.getUpdatedAt());
        return dto;
    }

    private OrderResponse toOrderResponse(Order o) {
        List<OrderAllocation> allAllocs = allocationRepository.findByOrderIdOrderByCreatedAtAsc(o.getId());
        Map<Long, Integer> allocByItem = new HashMap<>();
        Map<Long, Integer> compByItem = new HashMap<>();
        for (OrderAllocation a : allAllocs) {
            Long itemId = a.getOrderItem().getId();
            allocByItem.merge(itemId, a.getAssignedQuantity(), Integer::sum);
            compByItem.merge(itemId, a.getCompletedQuantity(), Integer::sum);
        }

        List<OrderItemResponse> itemDtos = o.getItems().stream().map(oi -> {
            OrderItemResponse dto = new OrderItemResponse();
            dto.setId(oi.getId());
            dto.setProductId(oi.getProduct().getId());
            dto.setProductName(oi.getProductName());
            dto.setQuantity(oi.getQuantity());
            dto.setAllocatedQuantity(allocByItem.getOrDefault(oi.getId(), 0));
            dto.setCompletedQuantity(compByItem.getOrDefault(oi.getId(), 0));
            dto.setUnitPrice(oi.getUnitPrice());
            dto.setSubtotal(oi.getSubtotal());
            return dto;
        }).toList();

        int totalQty = itemDtos.stream().mapToInt(OrderItemResponse::getQuantity).sum();
        int allocatedQty = allAllocs.stream().mapToInt(OrderAllocation::getAssignedQuantity).sum();
        int completedQty = allAllocs.stream().mapToInt(OrderAllocation::getCompletedQuantity).sum();
        double pct = totalQty > 0 ? Math.round((completedQty * 1000.0) / totalQty) / 10.0 : 0.0;

        OrderResponse dto = new OrderResponse();
        dto.setId(o.getId());
        dto.setOrderNumber(o.getOrderNumber());
        dto.setCustomerId(o.getCustomer().getId());
        dto.setCustomerName(o.getCustomer().getFullName());
        dto.setGroupId(o.getGroup().getId());
        dto.setGroupName(o.getGroup().getName());
        dto.setTotalAmount(o.getTotalAmount());
        dto.setStatus(o.getStatus());
        dto.setShippingAddress(o.getShippingAddress());
        dto.setContactPhone(o.getContactPhone());
        dto.setNotes(o.getNotes());
        dto.setTotalQuantity(totalQty);
        dto.setAllocatedQuantity(allocatedQty);
        dto.setCompletedQuantity(completedQty);
        dto.setCompletionPercentage(pct);
        dto.setItems(itemDtos);
        dto.setAllocations(allAllocs.stream().map(this::toAllocationResponse).toList());
        dto.setCreatedAt(o.getCreatedAt());
        dto.setUpdatedAt(o.getUpdatedAt());
        return dto;
    }
}
