package com.fooddelivery.backend.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fooddelivery.backend.dto.AddToCartRequest;
import com.fooddelivery.backend.dto.CartResponse;
import com.fooddelivery.backend.dto.UpdateCartItemRequest;
import com.fooddelivery.backend.entity.CartItem;
import com.fooddelivery.backend.service.CartService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @PostMapping("/items")
    public CartItem addFoodItem(@Valid @RequestBody AddToCartRequest request) {

        return cartService.addFoodItem(
                request.getFoodItemId(),
                request.getQuantity()
        );
    }

    @GetMapping
    public CartResponse getCart() {
        return cartService.getCart();
    }

    @PutMapping("/items/{foodItemId}")
    public CartResponse updateCartItem(
            @PathVariable Long foodItemId,
            @Valid @RequestBody UpdateCartItemRequest request) {

        return cartService.updateCartItem(
                foodItemId,
                request.getQuantity()
        );
    }

    @DeleteMapping("/items/{foodItemId}")
    public CartResponse removeCartItem(@PathVariable Long foodItemId) {
        return cartService.removeCartItem(foodItemId);
    }

    @DeleteMapping
    public CartResponse clearCart() {
        return cartService.clearCart();
    }
}
