package com.fooddelivery.backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.fooddelivery.backend.dto.RestaurantResponse;
import com.fooddelivery.backend.entity.Restaurant;
import com.fooddelivery.backend.repository.RestaurantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;

    public List<RestaurantResponse> getApprovedRestaurants() {

        List<Restaurant> restaurants =
                restaurantRepository.findByApprovalStatusOrderByNameAsc("APPROVED");

        return restaurants.stream()
                .map(restaurant -> new RestaurantResponse(
                        restaurant.getRestaurantId(),
                        restaurant.getName(),
                        restaurant.getAddress(),
                        restaurant.getPhone(),
                        restaurant.getIsOpen()
                ))
                .toList();
    }
    
    public RestaurantResponse getRestaurantById(Long restaurantId) {

    Restaurant restaurant = restaurantRepository.findById(restaurantId)
            .filter(r -> "APPROVED".equals(r.getApprovalStatus()))
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Restaurant not found"
            ));

    return new RestaurantResponse(
            restaurant.getRestaurantId(),
            restaurant.getName(),
            restaurant.getAddress(),
            restaurant.getPhone(),
            restaurant.getIsOpen()
    );
}
}