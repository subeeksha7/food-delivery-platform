package com.fooddelivery.backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.fooddelivery.backend.dto.FoodItemResponse;
import com.fooddelivery.backend.entity.FoodItem;
import com.fooddelivery.backend.entity.Restaurant;
import com.fooddelivery.backend.repository.FoodItemRepository;
import com.fooddelivery.backend.repository.RestaurantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FoodItemService {

    private final FoodItemRepository foodItemRepository;
    private final RestaurantRepository restaurantRepository;

    public List<FoodItemResponse> getRestaurantMenu(Long restaurantId) {

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .filter(r -> "APPROVED".equals(r.getApprovalStatus()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Restaurant not found"
                ));

        List<FoodItem> foodItems =
                foodItemRepository.findByRestaurantId(restaurant.getRestaurantId());

        return foodItems.stream()
                .map(foodItem -> new FoodItemResponse(
                        foodItem.getFoodItemId(),
                        foodItem.getName(),
                        foodItem.getDescription(),
                        foodItem.getPrice(),
                        foodItem.getIsAvailable(),foodItem.getImageUrl()
                ))
                .toList();
    }
}