package com.tomato.live.support;

import com.tomato.live.order.OrderEntity;
import com.tomato.live.order.OrderService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final OrderService orderService;
    private final RestClient restClient = RestClient.create();

    @Value("${app.ai.gemini-api-key:}")
    private String geminiApiKey;

    public SupportController(OrderService orderService) {
        this.orderService = orderService;
    }

    public record SupportRequest(String orderId, String question) {}

    @PostMapping("/ask")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public Map<String, Object> askSupport(@RequestBody SupportRequest req) {
        OrderEntity order = orderService.getOrder(req.orderId());
        String orderContext = String.format(
                "Order ID: %s, Status: %s, Total: %s, Rider: %s",
                order.getId(),
                order.getStatus(),
                order.getTotal(),
                order.getRiderId() != null ? order.getRiderId() : "Not assigned yet"
        );

        String reply = (geminiApiKey != null && !geminiApiKey.isBlank())
                ? callGeminiApi(orderContext, req.question())
                : generateSmartFallbackReply(order, req.question());

        return Map.of(
                "orderId", order.getId(),
                "status", order.getStatus(),
                "reply", reply
        );
    }

    private String callGeminiApi(String orderContext, String question) {
        try {
            String prompt = "You are Tomato Live AI Customer Support. Help the customer politely and briefly based on this live order data: "
                    + orderContext + ". Customer question: " + question;

            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.post()
                    .uri("https://googleapis.com" + geminiApiKey)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            var candidates = (List<Map<String, Object>>) response.get("candidates");
            var content = (Map<String, Object>) candidates.get(0).get("content");
            var parts = (List<Map<String, Object>>) content.get("parts");
            return parts.get(0).get("text").toString();
        } catch (Exception e) {
            return "Your order (" + orderContext + ") is being actively tracked. Our support team will assist you shortly.";
        }
    }

    private String generateSmartFallbackReply(OrderEntity order, String question) {
        return switch (order.getStatus()) {
            case PLACED -> "Your order is placed and waiting for the restaurant to accept it.";
            case ACCEPTED -> "Good news! The restaurant has accepted your order and is preparing your food.";
            case READY -> "Your food is packed and ready. A nearby rider is being assigned for pickup.";
            case PICKED_UP -> "Your rider (" + order.getRiderId() + ") has picked up your order and is on the way!";
            case DELIVERED -> "Your order has been delivered. Enjoy your meal!";
            case CANCELLED -> "This order was cancelled. Any applicable refund will be processed automatically.";
        };
    }
}