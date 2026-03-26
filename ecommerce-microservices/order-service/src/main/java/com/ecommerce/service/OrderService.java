package com.ecommerce.service;

import com.ecommerce.config.OrderEventPublisher;
import com.ecommerce.model.Order;
import com.ecommerce.model.OrderItem;
import com.ecommerce.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderEventPublisher eventPublisher;

    @Transactional
    public Order createOrder(String userId, List<OrderItem> items, String shippingAddress) {
        BigDecimal total = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = Order.builder()
                .userId(userId)
                .items(items)
                .totalAmount(total)
                .shippingAddress(shippingAddress)
                .build();

        items.forEach(item -> item.setOrder(order));
        Order saved = orderRepository.save(order);

        // Publish Kafka event
        eventPublisher.publishOrderCreated(saved.getId(), userId, total.doubleValue());
        log.info("Order created: {}", saved.getId());
        return saved;
    }

    public Order getOrderById(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    public List<Order> getOrdersByUser(String userId) {
        return orderRepository.findByUserId(userId);
    }

    @Transactional
    public Order updateOrderStatus(String orderId, Order.OrderStatus newStatus) {
        Order order = getOrderById(orderId);
        order.setStatus(newStatus);
        Order updated = orderRepository.save(order);
        eventPublisher.publishOrderStatusChanged(orderId, newStatus.name());
        return updated;
    }

    @Transactional
    public Order cancelOrder(String orderId) {
        Order order = getOrderById(orderId);
        if (order.getStatus() == Order.OrderStatus.SHIPPED || order.getStatus() == Order.OrderStatus.DELIVERED) {
            throw new RuntimeException("Cannot cancel order in status: " + order.getStatus());
        }
        return updateOrderStatus(orderId, Order.OrderStatus.CANCELLED);
    }
}
