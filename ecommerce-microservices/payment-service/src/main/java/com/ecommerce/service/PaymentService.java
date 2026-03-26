package com.ecommerce.service;

import com.ecommerce.model.Payment;
import com.ecommerce.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Transactional
    public Payment processPayment(String orderId, String userId, BigDecimal amount, Payment.PaymentMethod method) {
        // Simulate payment gateway call (90% success rate)
        boolean paymentSuccess = Math.random() > 0.1;

        Payment payment = Payment.builder()
                .orderId(orderId)
                .userId(userId)
                .amount(amount)
                .method(method)
                .status(paymentSuccess ? Payment.PaymentStatus.SUCCESS : Payment.PaymentStatus.FAILED)
                .transactionReference(paymentSuccess ? "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase() : null)
                .failureReason(paymentSuccess ? null : "Insufficient funds")
                .build();

        Payment saved = paymentRepository.save(payment);

        // Publish payment event to Kafka
        publishPaymentEvent(saved);
        log.info("Payment {} for order {}: {}", saved.getId(), orderId, saved.getStatus());
        return saved;
    }

    public Payment getPaymentByOrderId(String orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found for order: " + orderId));
    }

    @Transactional
    public Payment refundPayment(String paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));
        if (payment.getStatus() != Payment.PaymentStatus.SUCCESS) {
            throw new RuntimeException("Only successful payments can be refunded");
        }
        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        Payment refunded = paymentRepository.save(payment);
        publishPaymentEvent(refunded);
        return refunded;
    }

    private void publishPaymentEvent(Payment payment) {
        try {
            Map<String, Object> event = Map.of(
                "paymentId", payment.getId(),
                "orderId", payment.getOrderId(),
                "userId", payment.getUserId(),
                "amount", payment.getAmount(),
                "status", payment.getStatus().name(),
                "event", "PAYMENT_" + payment.getStatus().name()
            );
            kafkaTemplate.send("payment-events", payment.getOrderId(), objectMapper.writeValueAsString(event));
        } catch (Exception e) {
            log.error("Failed to publish payment event: {}", e.getMessage());
        }
    }
}
