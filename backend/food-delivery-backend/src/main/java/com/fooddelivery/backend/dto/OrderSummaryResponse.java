package com.fooddelivery.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderSummaryResponse {

    private Long orderId;
    private Long restaurantId;
    private BigDecimal totalAmount;
    private String orderStatus;
    private LocalDateTime createdAt;
}