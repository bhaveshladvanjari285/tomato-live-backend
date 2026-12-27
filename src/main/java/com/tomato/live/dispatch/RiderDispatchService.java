package com.tomato.live.dispatch;

import com.tomato.live.order.OrderEntity;
import com.tomato.live.order.OrderService;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RiderDispatchService {

    private static final String AVAILABLE_RIDERS_KEY = "riders:available:geo";
    private final StringRedisTemplate redisTemplate;
    private final OrderService orderService;

    public RiderDispatchService(StringRedisTemplate redisTemplate, OrderService orderService) {
        this.redisTemplate = redisTemplate;
        this.orderService = orderService;
    }

    // रायडर ऑनलाइन आल्यावर किंवा लोकेशन अपडेट केल्यावर Redis मध्ये सेव्ह करणे
    public void updateRiderLocation(String riderId, double longitude, double latitude, boolean available) {
        if (available) {
            redisTemplate.opsForGeo().add(AVAILABLE_RIDERS_KEY, new Point(longitude, latitude), riderId);
        } else {
            redisTemplate.opsForGeo().remove(AVAILABLE_RIDERS_KEY, riderId);
        }
    }

    // रेस्टॉरंटच्या ५ किमी परिसरातील सर्वात जवळचा रायडर शोधून ऑर्डरला असाइन करणे
    public OrderEntity autoDispatchNearestRider(String orderId, double restaurantLon, double restaurantLat) {
        Circle searchArea = new Circle(new Point(restaurantLon, restaurantLat), new Distance(5.0, Metrics.KILOMETERS));
        RedisGeoCommands.GeoRadiusCommandArgs args = RedisGeoCommands.GeoRadiusCommandArgs
                .newGeoRadiusArgs()
                .includeDistance()
                .sortAscending()
                .limit(1);

        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(AVAILABLE_RIDERS_KEY, searchArea, args);

        if (results == null || results.getContent().isEmpty()) {
            throw new IllegalStateException("No available riders found within 5 km");
        }

        String nearestRiderId = results.getContent().get(0).getContent().getName();
        OrderEntity updatedOrder = orderService.assignRider(orderId, nearestRiderId);
        
        // ऑर्डर मिळाल्यावर रायडरला उपलब्ध यादीतून तात्पुरते काढणे
        redisTemplate.opsForGeo().remove(AVAILABLE_RIDERS_KEY, nearestRiderId);
        return updatedOrder;
    }
}