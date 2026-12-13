package com.fooddelivery.backend.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fooddelivery.backend.dto.CartItemResponse;
import com.fooddelivery.backend.dto.CartResponse;
import com.fooddelivery.backend.entity.Cart;
import com.fooddelivery.backend.entity.CartItem;
import com.fooddelivery.backend.entity.FoodItem;
import com.fooddelivery.backend.entity.Restaurant;
import com.fooddelivery.backend.exception.ResourceNotFoundException;
import com.fooddelivery.backend.repository.CartItemRepository;
import com.fooddelivery.backend.repository.CartRepository;
import com.fooddelivery.backend.repository.FoodItemRepository;
import com.fooddelivery.backend.repository.RestaurantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final FoodItemRepository foodItemRepository;
    private final RestaurantRepository restaurantRepository;

    @Transactional
    public CartItem addFoodItem(Long foodItemId, Integer quantity) {

        // Get the authenticated customer's ID from JWT authentication
        Long customerId = getCurrentCustomerId();

        // Validate quantity
        if (quantity == null || quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero"
            );
        }

        // Find the requested food item
        FoodItem foodItem = foodItemRepository.findById(foodItemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Food item not found"
                ));

        // Check whether the food item is available
        if (!Boolean.TRUE.equals(foodItem.getIsAvailable())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Food item is currently unavailable"
            );
        }

        // Find the restaurant that owns this food item
        Restaurant restaurant = restaurantRepository
                .findById(foodItem.getRestaurantId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Restaurant not found"
                ));

        // Validate restaurant approval
        if (!"APPROVED".equals(restaurant.getApprovalStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Restaurant is not approved"
            );
        }

        // Check whether the restaurant is open
        if (!Boolean.TRUE.equals(restaurant.getIsOpen())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Restaurant is currently closed"
            );
        }

        // Find the customer's active cart
        Cart cart = cartRepository
                .findByCustomerIdAndStatus(customerId, "ACTIVE")
                .orElse(null);

        // Create a new cart if no active cart exists
        if (cart == null) {

            cart = new Cart();
            cart.setCustomerId(customerId);
            cart.setRestaurantId(foodItem.getRestaurantId());
            cart.setStatus("ACTIVE");

            cart = cartRepository.save(cart);
        }

        // Prevent items from different restaurants in one cart
        if (!cart.getRestaurantId().equals(foodItem.getRestaurantId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Your cart contains items from another restaurant. "
                    + "Please confirm if you want to clear it and start a new cart."
            );
        }

        // Check whether the food item already exists in this cart
        CartItem cartItem = cartItemRepository
                .findByCartIdAndFoodItemId(
                        cart.getCartId(),
                        foodItemId
                )
                .orElse(null);

        // Increase quantity if item exists; otherwise create it
        if (cartItem != null) {

            cartItem.setQuantity(cartItem.getQuantity() + quantity);

        } else {

            cartItem = new CartItem();
            cartItem.setCartId(cart.getCartId());
            cartItem.setFoodItemId(foodItemId);
            cartItem.setQuantity(quantity);
        }

        // Save and return the updated cart item
        return cartItemRepository.save(cartItem);
    }

    private Long getCurrentCustomerId() {

        String customerId = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal()
                .toString();

        return Long.parseLong(customerId);
    }

    @Transactional(readOnly = true)
    public CartResponse getCart() {

        // 1. Get the logged-in customer's ID
        Long customerId = getCurrentCustomerId();

        // 2. Find the customer's active cart
        Cart cart = cartRepository
                .findByCustomerIdAndStatus(customerId, "ACTIVE")
                .orElseThrow(()
                        -> new ResourceNotFoundException("Active cart not found"));

        // 3. Get all items belonging to this cart
        List<CartItem> cartItems
                = cartItemRepository.findByCartId(cart.getCartId());

        // 4. Prepare the response
        List<CartItemResponse> itemResponses = new ArrayList<>();

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartItem cartItem : cartItems) {

            // Fetch the latest food item details
            FoodItem foodItem = foodItemRepository
                    .findById(cartItem.getFoodItemId())
                    .orElseThrow(()
                            -> new ResourceNotFoundException("Food item not found"));

            // Get current menu price
            BigDecimal unitPrice = foodItem.getPrice();

            // Calculate price for this cart item
            BigDecimal totalPrice = unitPrice.multiply(
                    BigDecimal.valueOf(cartItem.getQuantity())
            );

            // Map entity data to response DTO
            CartItemResponse itemResponse = new CartItemResponse();

            itemResponse.setFoodItemId(foodItem.getFoodItemId());
            itemResponse.setName(foodItem.getName());
            itemResponse.setQuantity(cartItem.getQuantity());
            itemResponse.setUnitPrice(unitPrice);
            itemResponse.setTotalPrice(totalPrice);

            itemResponses.add(itemResponse);

            // Add item total to cart subtotal
            subtotal = subtotal.add(totalPrice);
        }

        // 5. Build final cart response
        CartResponse response = new CartResponse();

        response.setCartId(cart.getCartId());
        response.setRestaurantId(cart.getRestaurantId());
        response.setItems(itemResponses);
        response.setSubtotal(subtotal);

        return response;
    }

    @Transactional
    public CartResponse updateCartItem(Long foodItemId, Integer quantity) {

        // 1. Get logged-in customer
        Long customerId = getCurrentCustomerId();

        // 2. Find customer's active cart
        Cart cart = cartRepository
                .findByCustomerIdAndStatus(customerId, "ACTIVE")
                .orElseThrow(()
                        -> new ResourceNotFoundException("Active cart not found"));

        // 3. Find the requested item in this cart
        CartItem cartItem = cartItemRepository
                .findByCartIdAndFoodItemId(cart.getCartId(), foodItemId)
                .orElseThrow(()
                        -> new ResourceNotFoundException("Cart item not found"));

        // 4. If quantity is zero, remove the item
        if (quantity == 0) {
            cartItemRepository.delete(cartItem);
        } else {
            // Otherwise, replace the existing quantity
            cartItem.setQuantity(quantity);
            cartItemRepository.save(cartItem);
        }

        // 5. Return the updated cart
        return getCart();
    }

    @Transactional
    public CartResponse removeCartItem(Long foodItemId) {

        // Get logged-in customer
        Long customerId = getCurrentCustomerId();

        // Find active cart
        Cart cart = cartRepository
                .findByCustomerIdAndStatus(customerId, "ACTIVE")
                .orElseThrow(()
                        -> new ResourceNotFoundException("Active cart not found"));

        // Find item in this cart
        CartItem cartItem = cartItemRepository
                .findByCartIdAndFoodItemId(cart.getCartId(), foodItemId)
                .orElseThrow(()
                        -> new ResourceNotFoundException("Cart item not found"));

        // Delete item
        cartItemRepository.delete(cartItem);

        // Return updated cart
        return getCart();
    }

    @Transactional
    public CartResponse clearCart() {

        // 1. Get logged-in customer
        Long customerId = getCurrentCustomerId();

        // 2. Find active cart
        Cart cart = cartRepository
                .findByCustomerIdAndStatus(customerId, "ACTIVE")
                .orElseThrow(()
                        -> new ResourceNotFoundException("Active cart not found"));

        // 3. Find all items in the cart
        List<CartItem> cartItems
                = cartItemRepository.findByCartId(cart.getCartId());

        // 4. Delete all cart items
        cartItemRepository.deleteAll(cartItems);

        // 5. Return empty cart
        return getCart();
    }
}
