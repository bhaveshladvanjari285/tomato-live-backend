package com.tomato.live.order;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateOrderRequest(
        @NotBlank String customerId,
        @NotBlank String restaurantId,
        @NotNull @DecimalMin("0.01") BigDecimal total
) {}
