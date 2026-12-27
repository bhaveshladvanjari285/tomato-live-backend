package com.tomato.live.health;

import com.tomato.live.dispatch.RiderDispatchService;
import com.tomato.live.order.*;
import com.tomato.live.payment.PaymentWebhookController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TomatoLiveFeaturesTest {

    private OrderRepository orderRepository;
    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOps;
    private GeoOperations<String, String> geoOps;
    private OrderService orderService;
    private RiderDispatchService dispatchService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        redisTemplate = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        geoOps = mock(GeoOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(redisTemplate.opsForGeo()).thenReturn(geoOps);

        orderService = new OrderService(orderRepository, redisTemplate);
        dispatchService = new RiderDispatchService(redisTemplate, orderService);
    }

    @Test
    void shouldReturnExistingOrderWhenIdempotencyKeyReused() {
        OrderEntity existing = new OrderEntity("cust-1", "rest-1", new BigDecimal("250.00"));
        when(valueOps.get("idempotency:order:key-123")).thenReturn("order-1");
        when(orderRepository.findById("order-1")).thenReturn(Optional.of(existing));

        OrderEntity result = orderService.createOrder(
                new CreateOrderRequest("cust-1", "rest-1", new BigDecimal("250.00")),
                "key-123"
        );

        assertSame(existing, result);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void shouldBlockInvalidOrderStatusTransition() {
        OrderEntity order = new OrderEntity("cust-1", "rest-1", new BigDecimal("300.00"));
        when(orderRepository.findById("order-1")).thenReturn(Optional.of(order));

        // PLACED मधून थेट DELIVERED करता येऊ नये
        assertThrows(IllegalStateException.class, () ->
                orderService.updateStatus("order-1", OrderStatus.DELIVERED)
        );
    }

    @Test
    void shouldAutoDispatchNearestAvailableRider() {
        OrderEntity order = new OrderEntity("cust-1", "rest-1", new BigDecimal("400.00"));
        when(orderRepository.findById("order-1")).thenReturn(Optional.of(order));
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        var location = new RedisGeoCommands.GeoLocation<>("rider-42", new Point(75.56, 21.00));
        var geoResult = new GeoResult<>(location, new Distance(0.8, Metrics.KILOMETERS));
        when(geoOps.radius(eq("riders:available:geo"), any(Circle.class), any()))
                .thenReturn(new GeoResults<>(List.of(geoResult)));

        OrderEntity dispatched = dispatchService.autoDispatchNearestRider("order-1", 75.56, 21.00);

        assertEquals("rider-42", dispatched.getRiderId());
        verify(geoOps).remove("riders:available:geo", "rider-42");
    }

    @Test
    void shouldVerifyValidHmacWebhookSignatureAndRejectInvalid() throws Exception {
        PaymentWebhookController controller = new PaymentWebhookController();
        String secret = "test-webhook-secret";
        ReflectionTestUtils.setField(controller, "webhookSecret", secret);

        String payload = "{\"event\":\"payment.captured\",\"orderId\":\"order-1\"}";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String validSig = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));

        var validRes = controller.handleWebhook(validSig, payload);
        var invalidRes = controller.handleWebhook("wrong-signature", payload);

        assertEquals(HttpStatus.OK, validRes.getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, invalidRes.getStatusCode());
    }
}