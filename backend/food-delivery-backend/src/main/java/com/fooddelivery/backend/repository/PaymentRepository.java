package com.fooddelivery.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fooddelivery.backend.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

}