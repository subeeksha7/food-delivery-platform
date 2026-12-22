package com.fooddelivery.backend.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter 
@Setter 
@Entity 
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "restaurant_id", nullable = false)
    private Long restaurantId;

    @Column(name = "delivery_partner_id")
    private Long deliveryPartnerId;

    @Column(name = "address_id")
    private Long addressId;

    @Column(name = "delivery_house_details", nullable = false,length = 150)
    private String deliveryHouseDetails;

    @Column(name = "delivery_street",nullable = false,length = 150)
    private String deliveryStreet;

    @Column(name = "delivery_city",nullable = false,length = 100)
    private String deliveryCity;

    @Column(name = "delivery_pincode",nullable = false,length = 10)
    private String deliveryPincode;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "delivery_fee",nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryFee;

    @Column(name = "discount_amount",nullable = false, precision = 10, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "total_amount",nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "order_status", nullable = false, length = 30)
    private String orderStatus;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    
}
