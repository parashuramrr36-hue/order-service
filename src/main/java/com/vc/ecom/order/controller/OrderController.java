
package com.vc.ecom.order.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vc.ecom.order.dto.CreateOrderRequest;
import com.vc.ecom.order.dto.OrderResponse;
import com.vc.ecom.order.dto.SagaStepLogResponse;
import com.vc.ecom.order.entity.OrderStatus;
import com.vc.ecom.order.service.OrderService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    // Constructor
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody CreateOrderRequest request) {

        OrderResponse order = orderService.placeOrder(request);

        return ResponseEntity
                .created(URI.create("/api/orders/" + order.id()))
                .body(order);
    }

    @GetMapping("/{orderId}")
    public OrderResponse get(
            @PathVariable @Positive Long orderId) {

        return orderService.getOrder(orderId);
    }

    @GetMapping
    public List<OrderResponse> list(
            @RequestParam(required = false) @Positive Long customerId,
            @RequestParam(required = false) OrderStatus status) {

        return orderService.getOrders(customerId, status);
    }

    @GetMapping("/{orderId}/saga-logs")
    public List<SagaStepLogResponse> sagaLog(
            @PathVariable @Positive Long orderId) {

        return orderService.getSagaLog(orderId);
    }
}
