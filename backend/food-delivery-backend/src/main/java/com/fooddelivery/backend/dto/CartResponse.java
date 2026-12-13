package com.fooddelivery.backend.dto;

import java.math.BigDecimal;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CartResponse {

    private Long cartId;
    private Long restaurantId;
    private List<CartItemResponse> items;
    private BigDecimal subtotal;
}