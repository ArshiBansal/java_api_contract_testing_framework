package com.example.apicontract.api;

import com.example.apicontract.model.ApiErrorResponse;
import com.example.apicontract.model.CreateOrderRequest;
import com.example.apicontract.model.OrderResponse;
import com.example.apicontract.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrdersController {
    private final OrderService orderService;
    private final String readerToken;
    private final String adminToken;

    public OrdersController(
            OrderService orderService,
            @Value("${orders.auth.reader-token:demo-reader-token}") String readerToken,
            @Value("${orders.auth.admin-token:demo-admin-token}") String adminToken) {
        this.orderService = orderService;
        this.readerToken = readerToken;
        this.adminToken = adminToken;
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<?> getOrder(
            @PathVariable String orderId,
            @RequestHeader(name = "Authorization", required = false) String authorization) {
        if (hasToken(authorization, adminToken)) {
            return error(HttpStatus.FORBIDDEN, "insufficient_permissions");
        }
        if (!hasToken(authorization, readerToken)) {
            return error(HttpStatus.UNAUTHORIZED, "unauthorized");
        }

        long parsedOrderId;
        try {
            parsedOrderId = Long.parseLong(orderId);
        } catch (NumberFormatException exception) {
            return error(HttpStatus.BAD_REQUEST, "invalid_order_id");
        }
        if (parsedOrderId < 1) {
            return error(HttpStatus.BAD_REQUEST, "invalid_order_id");
        }

        OrderResponse order = orderService.findOrder(parsedOrderId);
        return order == null
                ? error(HttpStatus.NOT_FOUND, "order_not_found")
                : ResponseEntity.ok(order);
    }

    @PostMapping
    public ResponseEntity<?> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader(name = "Authorization", required = false) String authorization) {
        if (hasToken(authorization, readerToken)) {
            return error(HttpStatus.FORBIDDEN, "insufficient_permissions");
        }
        if (!hasToken(authorization, adminToken)) {
            return error(HttpStatus.UNAUTHORIZED, "unauthorized");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(request));
    }

    private static boolean hasToken(String authorization, String token) {
        return authorization != null && authorization.equals("Bearer " + token);
    }

    private static ResponseEntity<ApiErrorResponse> error(HttpStatus status, String error) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(error));
    }
}
