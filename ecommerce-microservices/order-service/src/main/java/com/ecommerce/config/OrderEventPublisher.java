package com.ecommerce.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishOrderCreated(String orderId, String userId, double totalAmount) {
        publishEvent("order-created", orderId, Map.of(
            "orderId", orderId,
            "userId", userId,
            "totalAmount", totalAmount,
            "event", "ORDER_CREATED"
        ));
    }

    public void publishOrderStatusChanged(String orderId, String newStatus) {
        publishEvent("order-status-changed", orderId, Map.of(
            "orderId", orderId,
            "status", newStatus,
            "event", "ORDER_STATUS_CHANGED"
        ));
    }

    private void publishEvent(String topic, String key, Map<String, Object> payload) {
        try {
            String message = objectMapper.writeValueAsString(payload);
            kafkaTemplate.send(topic, key, message);
            log.info("Published event to topic '{}': {}", topic, message);
        } catch (Exception e) {
            log.error("Failed to publish event to topic '{}': {}", topic, e.getMessage());
        }
    }
}
