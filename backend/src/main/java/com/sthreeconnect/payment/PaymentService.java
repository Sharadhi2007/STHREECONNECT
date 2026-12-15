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
    public JSONObject createPaymentOrder(String orderNumber) throws Exception {

        var customer = securityUtils.getCurrentUser();

        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You cannot pay for this order");
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "This order is cancelled");
        }

        if (keyId == null || keyId.isBlank()
                || keySecret == null || keySecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment service is not configured");
        }

        Payment payment = paymentRepository.findByOrder_Id(order.getId())
                .orElseGet(Payment::new);

        if ("PAID".equals(payment.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Order is already paid");
        }

        long amountPaise = order.getTotalAmount()
                .multiply(new BigDecimal("100"))
                .longValueExact();

        RazorpayClient client = new RazorpayClient(keyId, keySecret);

        JSONObject request = new JSONObject();
        request.put("amount", amountPaise);
        request.put("currency", "INR");
        request.put("receipt", order.getOrderNumber());

        com.razorpay.Order razorpayOrder =
                client.orders.create(request);

        payment.setOrder(order);
        payment.setAmount(order.getTotalAmount());
        payment.setStatus("PENDING");
        payment.setRazorpayOrderId(razorpayOrder.get("id"));

        paymentRepository.save(payment);

        JSONObject result = new JSONObject();
        result.put("keyId", keyId.toString());
        result.put("razorpayOrderId", razorpayOrder.get("id").toString());
        result.put("amount", amountPaise);
        result.put("currency", "INR");

        return result;
    }

    @Transactional
    public void verifyPayment(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature) throws Exception {

        Payment payment = paymentRepository
                .findByRazorpayOrderId(razorpayOrderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment record not found"));

        var customer = securityUtils.getCurrentUser();

        if (!payment.getOrder().getCustomer().getId()
                .equals(customer.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Payment does not belong to you");
        }

        if ("PAID".equals(payment.getStatus())) {
            return;
        }

        boolean valid = Utils.verifySignature(
                razorpayOrderId + "|" + razorpayPaymentId,
                razorpaySignature,
                keySecret
        );

        if (!valid) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid payment signature");
        }

        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setStatus("PAID");

        Order order = payment.getOrder();
        order.setStatus(OrderStatus.CONFIRMED);

        paymentRepository.save(payment);
        orderRepository.save(order);
    }
}