package com.fooddelivery.backend.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fooddelivery.backend.dto.OrderItemResponse;
import com.fooddelivery.backend.dto.OrderResponse;
import com.fooddelivery.backend.dto.OrderSummaryResponse;
import com.fooddelivery.backend.dto.PlaceOrderRequest;
import com.fooddelivery.backend.entity.Address;
import com.fooddelivery.backend.entity.Cart;
import com.fooddelivery.backend.entity.CartItem;
import com.fooddelivery.backend.entity.FoodItem;
import com.fooddelivery.backend.entity.Order;
import com.fooddelivery.backend.entity.OrderItem;
import com.fooddelivery.backend.entity.Payment;
import com.fooddelivery.backend.entity.Restaurant;
import com.fooddelivery.backend.exception.ResourceNotFoundException;
import com.fooddelivery.backend.repository.AddressRepository;
import com.fooddelivery.backend.repository.CartItemRepository;
import com.fooddelivery.backend.repository.CartRepository;
import com.fooddelivery.backend.repository.FoodItemRepository;
import com.fooddelivery.backend.repository.OrderItemRepository;
import com.fooddelivery.backend.repository.OrderRepository;
import com.fooddelivery.backend.repository.PaymentRepository;
import com.fooddelivery.backend.repository.RestaurantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final FoodItemRepository foodItemRepository;
    private final RestaurantRepository restaurantRepository;

    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {

        // 1. Get authenticated customer ID
        Long customerId = getCurrentCustomerId();

        // 2. Validate customer's delivery address
        Address address = addressRepository
                .findByAddressIdAndCustomerId(
                        request.getAddressId(), customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Delivery address not found"));

        // 3. Find customer's active cart
        Cart cart = cartRepository
                .findByCustomerIdAndStatus(customerId, "ACTIVE")
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Active cart not found"));

        // 4. Get cart items
        List<CartItem> cartItems =
                cartItemRepository.findByCartId(cart.getCartId());

        if (cartItems.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot place an order with an empty cart");
        }

        // 5. Validate restaurant
        Restaurant restaurant = restaurantRepository
                .findById(cart.getRestaurantId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Restaurant not found"));

        if (!"APPROVED".equals(restaurant.getApprovalStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Restaurant is not approved");
        }

        if (!Boolean.TRUE.equals(restaurant.getIsOpen())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Restaurant is currently closed");
        }

        // 6. Calculate subtotal using current menu prices
        BigDecimal subtotal = BigDecimal.ZERO;

        List<OrderItem> orderItems = new ArrayList<>();
        List<OrderItemResponse> itemResponses = new ArrayList<>();

        for (CartItem cartItem : cartItems) {

            FoodItem foodItem = foodItemRepository
                    .findById(cartItem.getFoodItemId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Food item not found"));

            if (!Boolean.TRUE.equals(foodItem.getIsAvailable())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        foodItem.getName() + " is currently unavailable");
            }

            if (!foodItem.getRestaurantId().equals(cart.getRestaurantId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cart contains an item from another restaurant");
            }

            BigDecimal unitPrice = foodItem.getPrice();

            BigDecimal itemTotal = unitPrice.multiply(
                    BigDecimal.valueOf(cartItem.getQuantity()));

            subtotal = subtotal.add(itemTotal);

            // Create permanent order item snapshot
            OrderItem orderItem = new OrderItem();

            orderItem.setFoodItemId(foodItem.getFoodItemId());
            orderItem.setItemNameSnapshot(foodItem.getName());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(unitPrice);

            orderItems.add(orderItem);

            // Prepare item response
            OrderItemResponse itemResponse = new OrderItemResponse();

            itemResponse.setFoodItemId(foodItem.getFoodItemId());
            itemResponse.setItemName(foodItem.getName());
            itemResponse.setQuantity(cartItem.getQuantity());
            itemResponse.setUnitPrice(unitPrice);
            itemResponse.setTotalPrice(itemTotal);

            itemResponses.add(itemResponse);
        }

        // 7. Calculate final amount
        BigDecimal deliveryFee = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;

        BigDecimal totalAmount = subtotal
                .add(deliveryFee)
                .subtract(discountAmount);

        // 8. Create order
        Order order = new Order();

        order.setCustomerId(customerId);
        order.setRestaurantId(cart.getRestaurantId());
        order.setAddressId(address.getAddressId());

        // Store delivery address snapshot
        order.setDeliveryHouseDetails(address.getHouseDetails());
        order.setDeliveryStreet(address.getStreet());
        order.setDeliveryCity(address.getCity());
        order.setDeliveryPincode(address.getPincode());

        order.setSubtotal(subtotal);
        order.setDeliveryFee(deliveryFee);
        order.setDiscountAmount(discountAmount);
        order.setTotalAmount(totalAmount);

        order.setOrderStatus("PENDING_PAYMENT");
        order.setCreatedAt(LocalDateTime.now());

        // Save order first to generate order ID
        order = orderRepository.save(order);

        // 9. Connect and save order items
        for (OrderItem orderItem : orderItems) {
            orderItem.setOrderId(order.getOrderId());
        }

        orderItemRepository.saveAll(orderItems);

        // 10. Create pending payment record
        Payment payment = new Payment();

        payment.setOrderId(order.getOrderId());
        payment.setAmount(totalAmount);
        payment.setPaymentStatus("PENDING");

        paymentRepository.save(payment);

        // 11. Mark cart as checked out
        cart.setStatus("CHECKED_OUT");
        cartRepository.save(cart);

        // 12. Prepare final order response
        OrderResponse response = new OrderResponse();

        response.setOrderId(order.getOrderId());
        response.setRestaurantId(order.getRestaurantId());

        response.setDeliveryHouseDetails(order.getDeliveryHouseDetails());
        response.setDeliveryStreet(order.getDeliveryStreet());
        response.setDeliveryCity(order.getDeliveryCity());
        response.setDeliveryPincode(order.getDeliveryPincode());

        response.setItems(itemResponses);

        response.setSubtotal(subtotal);
        response.setDeliveryFee(deliveryFee);
        response.setDiscountAmount(discountAmount);
        response.setTotalAmount(totalAmount);

        response.setOrderStatus(order.getOrderStatus());
        response.setCreatedAt(order.getCreatedAt());

        return response;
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
public List<OrderSummaryResponse> getMyOrders() {

    Long customerId = getCurrentCustomerId();

    List<Order> orders =
            orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);

    return orders.stream().map(order -> {
        OrderSummaryResponse response = new OrderSummaryResponse();

        response.setOrderId(order.getOrderId());
        response.setRestaurantId(order.getRestaurantId());
        response.setTotalAmount(order.getTotalAmount());
        response.setOrderStatus(order.getOrderStatus());
        response.setCreatedAt(order.getCreatedAt());

        return response;
    }).toList();
}
@Transactional(readOnly = true)
public OrderResponse getOrderDetails(Long orderId) {

    Long customerId = getCurrentCustomerId();

    Order order = orderRepository
            .findByOrderIdAndCustomerId(orderId, customerId)
            .orElseThrow(() ->
                    new ResourceNotFoundException("Order not found"));

    List<OrderItem> orderItems =
            orderItemRepository.findByOrderId(orderId);

    List<OrderItemResponse> itemResponses = orderItems.stream()
            .map(item -> {
                OrderItemResponse response = new OrderItemResponse();

                response.setFoodItemId(item.getFoodItemId());
                response.setItemName(item.getItemNameSnapshot());
                response.setQuantity(item.getQuantity());
                response.setUnitPrice(item.getUnitPrice());

                BigDecimal itemTotal = item.getUnitPrice()
                        .multiply(BigDecimal.valueOf(item.getQuantity()));

                response.setTotalPrice(itemTotal);

                return response;
            })
            .toList();

    OrderResponse response = new OrderResponse();

    response.setOrderId(order.getOrderId());
    response.setRestaurantId(order.getRestaurantId());
    response.setDeliveryHouseDetails(order.getDeliveryHouseDetails());
    response.setDeliveryStreet(order.getDeliveryStreet());
    response.setDeliveryCity(order.getDeliveryCity());
    response.setDeliveryPincode(order.getDeliveryPincode());
    response.setItems(itemResponses);
    response.setSubtotal(order.getSubtotal());
    response.setDeliveryFee(order.getDeliveryFee());
    response.setDiscountAmount(order.getDiscountAmount());
    response.setTotalAmount(order.getTotalAmount());
    response.setOrderStatus(order.getOrderStatus());
    response.setCreatedAt(order.getCreatedAt());

    return response;
}
}