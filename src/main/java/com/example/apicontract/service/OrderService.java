package com.example.apicontract.service;

import com.example.apicontract.model.CreateOrderRequest;
import com.example.apicontract.model.OrderResponse;
import com.example.apicontract.persistence.OrderEntity;
import com.example.apicontract.persistence.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class OrderService {
    private static final BigDecimal DEMO_UNIT_PRICE = new BigDecimal("12.50");

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public OrderResponse findOrder(long orderId) {
        return orderRepository.findById(orderId)
                .map(OrderService::toResponse)
                .orElse(null);
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        BigDecimal total = DEMO_UNIT_PRICE.multiply(BigDecimal.valueOf(request.quantity()));
        return toResponse(orderRepository.save(
                new OrderEntity(request.sku().trim(), request.quantity(), total)));
    }

    private static OrderResponse toResponse(OrderEntity order) {
        return new OrderResponse(
                Math.toIntExact(order.getId()),
                order.getStatus(),
                order.getTotal().doubleValue(),
                order.getCurrency());
    }
}
