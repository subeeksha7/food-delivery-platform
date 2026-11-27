package com.fooddelivery.backend.dto;

import lombok.Getter;
import lombok.AllArgsConstructor;

@Getter
@AllArgsConstructor
public class RestaurantResponse {

    private Long restaurantId;
    private String name;
    private String address;
    private String phone;
    private Boolean isOpen;
}