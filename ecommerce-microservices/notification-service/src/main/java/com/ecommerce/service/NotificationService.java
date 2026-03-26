package com.ecommerce.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-created", groupId = "notification-group")
    public void handleOrderCreated(String message) {
        try {
            Map<?, ?> event = objectMapper.readValue(message, Map.class);
            String orderId = (String) event.get("orderId");
            String userId = (String) event.get("userId");
            log.info("📧 [EMAIL] Order confirmation sent to user {} for order {}", userId, orderId);
            sendEmail(userId, "Order Confirmation",
                "Your order " + orderId + " has been placed successfully! Total: $" + event.get("totalAmount"));
        } catch (Exception e) {
            log.error("Error handling order-created event: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "payment-events", groupId = "notification-group")
    public void handlePaymentEvent(String message) {
        try {
            Map<?, ?> event = objectMapper.readValue(message, Map.class);
            String status = (String) event.get("status");
            String userId = (String) event.get("userId");
            String orderId = (String) event.get("orderId");

            if ("SUCCESS".equals(status)) {
                log.info("📧 [EMAIL] Payment success notification sent to user {} for order {}", userId, orderId);
                sendEmail(userId, "Payment Successful",
                    "Payment of $" + event.get("amount") + " for order " + orderId + " was successful.");
            } else if ("FAILED".equals(status)) {
                log.info("📧 [EMAIL] Payment failure notification sent to user {} for order {}", userId, orderId);
                sendEmail(userId, "Payment Failed",
                    "Payment for order " + orderId + " failed. Please try again.");
            } else if ("REFUNDED".equals(status)) {
                log.info("📧 [EMAIL] Refund notification sent to user {} for order {}", userId, orderId);
                sendEmail(userId, "Refund Processed",
                    "Refund of $" + event.get("amount") + " for order " + orderId + " has been processed.");
            }
        } catch (Exception e) {
            log.error("Error handling payment event: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "order-status-changed", groupId = "notification-group")
    public void handleOrderStatusChanged(String message) {
        try {
            Map<?, ?> event = objectMapper.readValue(message, Map.class);
            String orderId = (String) event.get("orderId");
            String status = (String) event.get("status");
            log.info("📧 [EMAIL] Order status update sent for order {} — new status: {}", orderId, status);
        } catch (Exception e) {
            log.error("Error handling order-status-changed event: {}", e.getMessage());
        }
    }

    private void sendEmail(String userId, String subject, String body) {
        // In production: integrate with SendGrid, AWS SES, or JavaMailSender
        log.info("  → Subject: {} | Body: {}", subject, body);
    }
}
