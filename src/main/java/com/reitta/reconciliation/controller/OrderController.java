package com.reitta.reconciliation.controller;

import com.reitta.reconciliation.dto.CreateOrderRequest;
import com.reitta.reconciliation.dto.OrderResponse;
import com.reitta.reconciliation.entity.OrderStatus;
import com.reitta.reconciliation.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse order = orders.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{orderCode}")
                .buildAndExpand(order.orderCode())
                .toUri();
        return ResponseEntity.created(location).body(order);
    }

    @GetMapping
    public List<OrderResponse> list(@RequestParam(required = false) OrderStatus status) {
        return orders.list(status);
    }

    @GetMapping("/{orderCode}")
    public OrderResponse findByCode(@PathVariable String orderCode) {
        return orders.findByCode(orderCode);
    }
}
