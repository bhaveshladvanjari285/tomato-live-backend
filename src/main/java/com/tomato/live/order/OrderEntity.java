package com.tomato.live.order;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "orders", indexes = @Index(name = "idx_order_customer", columnList = "customerId"))
public class OrderEntity {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    @Column(nullable = false) private String customerId;
    @Column(nullable = false) private String restaurantId;
    private String riderId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PLACED;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal total;
    @Column(nullable = false) private Instant createdAt = Instant.now();
    @Version private long version;

    protected OrderEntity() {}
    public OrderEntity(String customerId, String restaurantId, BigDecimal total) {
        this.customerId = customerId; this.restaurantId = restaurantId; this.total = total;
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getRestaurantId() { return restaurantId; }
    public String getRiderId() { return riderId; }
    public void setRiderId(String riderId) { this.riderId = riderId; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public Instant getCreatedAt() { return createdAt; }
    public long getVersion() { return version; }
    public void setStatus(OrderStatus status) { this.status = status; }
}