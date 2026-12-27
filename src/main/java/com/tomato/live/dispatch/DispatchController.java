package com.tomato.live.dispatch;

import com.tomato.live.order.OrderEntity;
import com.tomato.live.order.OrderRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class DispatchController {

    private final RiderDispatchService dispatchService;
    private final OrderRepository orderRepository;

    public DispatchController(RiderDispatchService dispatchService, OrderRepository orderRepository) {
        this.dispatchService = dispatchService;
        this.orderRepository = orderRepository;
    }

    @PostMapping("/api/dispatch/riders/{riderId}/location")
    @PreAuthorize("hasRole('RIDER')")
    public Map<String, Object> updateLocation(@PathVariable String riderId,
                                              @RequestParam double lon,
                                              @RequestParam double lat,
                                              @RequestParam(defaultValue = "true") boolean available) {
        dispatchService.updateRiderLocation(riderId, lon, lat, available);
        return Map.of("riderId", riderId, "status", available ? "ONLINE" : "OFFLINE");
    }

    @PostMapping("/api/dispatch/orders/{orderId}/auto-assign")
    @PreAuthorize("hasAnyRole('RESTAURANT', 'ADMIN')")
    public Map<String, Object> autoAssign(@PathVariable String orderId,
                                          @RequestParam double restaurantLon,
                                          @RequestParam double restaurantLat) {
        OrderEntity order = dispatchService.autoDispatchNearestRider(orderId, restaurantLon, restaurantLat);
        return Map.of("orderId", order.getId(), "assignedRiderId", order.getRiderId(), "status", order.getStatus());
    }

    // Evaluation Contract Route: GET /api/riders/{id}/offers
    @GetMapping("/api/riders/{id}/offers")
    @PreAuthorize("hasAnyRole('RIDER', 'ADMIN')")
    public List<Map<String, Object>> getRiderOffers(@PathVariable String id) {
        return orderRepository.findAll().stream()
                .filter(o -> id.equals(o.getRiderId()))
                .map(o -> Map.<String, Object>of(
                        "orderId", o.getId(),
                        "restaurantId", o.getRestaurantId(),
                        "status", o.getStatus(),
                        "total", o.getTotal()
                ))
                .toList();
    }
}