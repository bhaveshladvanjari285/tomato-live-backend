package com.tomato.live.order;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository repository;
    private final StringRedisTemplate redisTemplate;

    public OrderService(OrderRepository repository, StringRedisTemplate redisTemplate) {
        this.repository = repository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public OrderEntity createOrder(CreateOrderRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key header is required");
        }

        String redisKey = "idempotency:order:" + idempotencyKey;
        String existingOrderId = redisTemplate.opsForValue().get(redisKey);
        if (existingOrderId != null) {
            return repository.findById(existingOrderId)
                    .orElseThrow(() -> new IllegalStateException("Cached order not found"));
        }

        OrderEntity saved = repository.save(
                new OrderEntity(request.customerId(), request.restaurantId(), request.total())
        );
        redisTemplate.opsForValue().set(redisKey, saved.getId(), Duration.ofHours(24));
        return saved;
    }

    public OrderEntity getOrder(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));
    }

    public List<OrderEntity> listByCustomer(String customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Transactional
    public OrderEntity updateStatus(String orderId, OrderStatus nextStatus) {
        OrderEntity order = getOrder(orderId);
        validateTransition(order.getStatus(), nextStatus);
        order.setStatus(nextStatus);
        return repository.save(order);
    }

    @Transactional
    public OrderEntity assignRider(String orderId, String riderId) {
        OrderEntity order = getOrder(orderId);
        if (order.getRiderId() != null) {
            throw new IllegalStateException("Rider already assigned to this order");
        }
        order.setRiderId(riderId);
        return repository.save(order);
    }

    private void validateTransition(OrderStatus current, OrderStatus next) {
        boolean valid = switch (current) {
            case PLACED -> next == OrderStatus.ACCEPTED || next == OrderStatus.CANCELLED;
            case ACCEPTED -> next == OrderStatus.READY || next == OrderStatus.CANCELLED;
            case READY -> next == OrderStatus.PICKED_UP;
            case PICKED_UP -> next == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
        if (!valid) {
            throw new IllegalStateException("Invalid status transition from " + current + " to " + next);
        }
    }
}