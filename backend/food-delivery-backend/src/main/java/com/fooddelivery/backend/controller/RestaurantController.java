package com.fooddelivery.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fooddelivery.backend.dto.FoodItemResponse;
import com.fooddelivery.backend.dto.RestaurantResponse;
import com.fooddelivery.backend.service.FoodItemService;
import com.fooddelivery.backend.service.RestaurantService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/restaurants")
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService restaurantService;
    private final FoodItemService foodItemService;

    @GetMapping
    public List<RestaurantResponse> getApprovedRestaurants() {
        return restaurantService.getApprovedRestaurants();
    }

    @GetMapping("/{restaurantId}")
    public RestaurantResponse getRestaurantById(@PathVariable Long restaurantId) {
        return restaurantService.getRestaurantById(restaurantId);
    }

    @GetMapping("/{restaurantId}/menu")
    public List<FoodItemResponse> getRestaurantMenu(@PathVariable Long restaurantId) {
        return foodItemService.getRestaurantMenu(restaurantId);
    }
}
