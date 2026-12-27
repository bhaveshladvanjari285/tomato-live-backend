package com.tomato.live.tracking;

import org.springframework.http.MediaType;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
public class TrackingController {

    private final SimpMessagingTemplate messagingTemplate;
    private final Map<String, List<SseEmitter>> sseEmitters = new ConcurrentHashMap<>();

    public TrackingController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public record LocationPayload(double lat, double lon) {}

    @MessageMapping("/orders/{orderId}/location")
    public void pushLocationWs(@DestinationVariable String orderId, LocationPayload payload) {
        broadcast(orderId, payload);
    }

    @PostMapping("/api/tracking/orders/{orderId}/location")
    @PreAuthorize("hasRole('RIDER')")
    public Map<String, Object> pushLocationRest(@PathVariable String orderId, @RequestBody LocationPayload payload) {
        return broadcast(orderId, payload);
    }

    // Evaluation Contract Route: GET /api/orders/{id}/track (SSE)
    @GetMapping(value = "/api/orders/{id}/track", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamOrderTracking(@PathVariable String id) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        sseEmitters.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> removeEmitter(id, emitter));
        emitter.onTimeout(() -> removeEmitter(id, emitter));
        emitter.onError(e -> removeEmitter(id, emitter));

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of("orderId", id, "status", "TRACKING_ACTIVE", "timestamp", Instant.now().toString())));
        } catch (IOException e) {
            removeEmitter(id, emitter);
        }
        return emitter;
    }

    private void removeEmitter(String orderId, SseEmitter emitter) {
        List<SseEmitter> list = sseEmitters.get(orderId);
        if (list != null) {
            list.remove(emitter);
        }
    }

    private Map<String, Object> broadcast(String orderId, LocationPayload payload) {
        Map<String, Object> event = Map.of(
                "orderId", orderId,
                "lat", payload.lat(),
                "lon", payload.lon(),
                "timestamp", Instant.now().toString()
        );
        messagingTemplate.convertAndSend("/topic/orders/" + orderId, event);

        List<SseEmitter> list = sseEmitters.get(orderId);
        if (list != null) {
            for (SseEmitter emitter : list) {
                try {
                    emitter.send(SseEmitter.event().name("location").data(event));
                } catch (IOException e) {
                    removeEmitter(orderId, emitter);
                }
            }
        }
        return event;
    }
}