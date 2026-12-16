package com.sthreeconnect.payment;

import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import com.sthreeconnect.entity.Order;
import com.sthreeconnect.entity.OrderStatus;
import com.sthreeconnect.repository.OrderRepository;
import com.sthreeconnect.security.SecurityUtils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@Service
public class PaymentService {

    @Value("${razorpay.key.id}")
    private String keyId;

    @Value("${razorpay.key.secret}")
    private String keySecret;

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final SecurityUtils securityUtils;

    public PaymentService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            SecurityUtils securityUtils) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public JSONObject createPaymentOrder(List<String> orderNumbers)
            throws Exception {

        var customer = securityUtils.getCurrentUser();

        if (orderNumbers == null || orderNumbers.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "No orders provided");
        }

        if (new HashSet<>(orderNumbers).size() != orderNumbers.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Duplicate orders provided");
        }

        if (keyId == null || keyId.isBlank()
                || keySecret == null || keySecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment service is not configured");
        }

        List<Order> orders = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (String orderNumber : orderNumbers) {

            Order order = orderRepository.findByOrderNumber(orderNumber)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Order not found"));

            if (!order.getCustomer().getId().equals(customer.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot pay for this order");
            }

            if (order.getStatus() != OrderStatus.NEW_ORDER) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Order is not awaiting payment: " + orderNumber);
            }

            orders.add(order);
            total = total.add(order.getTotalAmount());
        }

        long amountPaise = total
                .multiply(new BigDecimal("100"))
                .longValueExact();

        RazorpayClient client = new RazorpayClient(keyId, keySecret);

        JSONObject request = new JSONObject();
        request.put("amount", amountPaise);
        request.put("currency", "INR");
        request.put("receipt",
                "BATCH-" + UUID.randomUUID().toString().substring(0, 12));

        com.razorpay.Order razorpayOrder =
                client.orders.create(request);

        Payment payment = new Payment();
        payment.setOrders(orders);
        payment.setAmount(total);
        payment.setStatus("PENDING");
        payment.setRazorpayOrderId(
                razorpayOrder.get("id").toString());

        paymentRepository.save(payment);

        JSONObject result = new JSONObject();
        result.put("keyId", keyId);
        result.put("razorpayOrderId",
                razorpayOrder.get("id").toString());
        result.put("amount", amountPaise);
        result.put("currency", "INR");

        return result;
    }
    @Transactional
public JSONObject createPaymentForPendingOrders() throws Exception {

    var customer = securityUtils.getCurrentUser();

    List<String> orderNumbers = orderRepository
            .findByCustomerIdOrderByCreatedAtDesc(customer.getId())
            .stream()
            .filter(order -> order.getStatus() == OrderStatus.NEW_ORDER)
            .map(Order::getOrderNumber)
            .toList();

    if (orderNumbers.isEmpty()) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No pending orders found");
    }

    return createPaymentOrder(orderNumbers);
}

    @Transactional
    public void verifyPayment(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature) throws Exception {

        Payment payment = paymentRepository
                .findByRazorpayOrderId(razorpayOrderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment record not found"));

        var customer = securityUtils.getCurrentUser();

        if (payment.getOrders().stream().anyMatch(order ->
                !order.getCustomer().getId().equals(customer.getId()))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Payment does not belong to you");
        }

        if ("PAID".equals(payment.getStatus())) {
            return;
        }

        if (keySecret == null || keySecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment verification is not configured");
        }

        boolean valid = Utils.verifySignature(
                razorpayOrderId + "|" + razorpayPaymentId,
                razorpaySignature,
                keySecret
        );

        if (!valid) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment signature");
        }

        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setStatus("PAID");

        for (Order order : payment.getOrders()) {
            order.setStatus(OrderStatus.CONFIRMED);
            orderRepository.save(order);
        }

        paymentRepository.save(payment);
    }
    @Transactional(readOnly = true)
public List<Map<String, Object>> getPendingOrders() {

    var customer = securityUtils.getCurrentUser();

    return orderRepository
            .findByCustomerIdOrderByCreatedAtDesc(customer.getId())
            .stream()
            .filter(order -> order.getStatus() == OrderStatus.NEW_ORDER)
            .map(order -> {
                Map<String, Object> item = new HashMap<>();
                item.put("orderNumber", order.getOrderNumber());
                item.put("totalAmount", order.getTotalAmount());
                return item;
            })
            .toList();
}
}