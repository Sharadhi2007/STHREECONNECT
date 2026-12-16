package com.sthreeconnect.payment;

import org.json.JSONObject;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@PreAuthorize("hasRole('CUSTOMER')")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/orders")
    public ResponseEntity<Map<String, Object>> createPayment(
            @RequestBody List<String> orderNumbers) throws Exception {

        JSONObject result =
                paymentService.createPaymentOrder(orderNumbers);

        return ResponseEntity.ok(result.toMap());
    }
    @GetMapping("/pending")
public ResponseEntity<List<Map<String, Object>>> getPendingOrders() {

    List<Map<String, Object>> result =
            paymentService.getPendingOrders();

    return ResponseEntity.ok(result);
}
    @PostMapping("/pending")
    public ResponseEntity<Map<String, Object>> payPendingOrders()
            throws Exception {

        JSONObject result =
                paymentService.createPaymentForPendingOrders();

        return ResponseEntity.ok(result.toMap());
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verifyPayment(
            @RequestBody VerifyPaymentRequest request) throws Exception {

        paymentService.verifyPayment(
                request.razorpayOrderId(),
                request.razorpayPaymentId(),
                request.razorpaySignature()
        );

        return ResponseEntity.ok(
                Map.of("message", "Payment verified successfully")
        );
    }

    public record VerifyPaymentRequest(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature
    ) {}
}