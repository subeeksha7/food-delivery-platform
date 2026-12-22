package com.fooddelivery.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderResponse {

    private Long orderId;
    private Long restaurantId;

    private String deliveryHouseDetails;
    private String deliveryStreet;
    private String deliveryCity;
    private String deliveryPincode;

    private List<OrderItemResponse> items;

    private BigDecimal subtotal;
    private BigDecimal deliveryFee;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;

    private String orderStatus;
    private LocalDateTime createdAt;
}