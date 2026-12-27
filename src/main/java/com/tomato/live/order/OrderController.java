package com.tomato.live.order;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public Map<String, Object> create(@Valid @RequestBody CreateOrderRequest request,
                                      @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        OrderEntity saved = orderService.createOrder(request, key);
        return toResponse(saved);
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable String id) {
        return toResponse(orderService.getOrder(id));
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam String customerId) {
        return orderService.listByCustomer(customerId).stream().map(this::toResponse).toList();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RESTAURANT', 'RIDER', 'CUSTOMER')")
    public Map<String, Object> updateStatus(@PathVariable String id, @RequestParam OrderStatus status) {
        return toResponse(orderService.updateStatus(id, status));
    }

    private Map<String, Object> toResponse(OrderEntity o) {
        return Map.of(
                "id", o.getId(),
                "status", o.getStatus(),
                "total", o.getTotal(),
                "riderId", o.getRiderId() != null ? o.getRiderId() : "UNASSIGNED"
        );
    }
}