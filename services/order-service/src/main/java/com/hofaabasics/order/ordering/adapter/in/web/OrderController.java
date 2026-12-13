package com.hofaabasics.order.ordering.adapter.in.web;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.OrderSummary;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.in.ListMyOrdersUseCase;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderCommand;
import com.hofaabasics.platform.web.CursorPage;
import com.hofaabasics.platform.web.PageSizes;

import java.time.Instant;
import java.util.UUID;
import java.net.URI;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
class OrderController {

    record OrderSummaryResponse(UUID id, String status, long totalCents, Instant placedAt) {
        static OrderSummaryResponse from(OrderSummary s) {
            return new OrderSummaryResponse(s.id().value(), s.status().name(), s.total().cents(), s.placedAt());
        }
    }

    record PlacedResponse(UUID id) {}

    private final ListMyOrdersUseCase listMyOrders;
    private final PlaceOrderUseCase placeOrder;

    OrderController(ListMyOrdersUseCase listMyOrders, PlaceOrderUseCase placeOrder) {
        this.listMyOrders = listMyOrders;
        this.placeOrder = placeOrder;
    }


    /** GET /api/orders?size=20&cursor=... ; the customer is always the caller, never a parameter. */
    @GetMapping
    CursorPage<OrderSummaryResponse> mine(@AuthenticationPrincipal Jwt jwt,
                                          @RequestParam(required = false) String cursor,
                                          @RequestParam(required = false) Integer size) {
        var page = listMyOrders.list(new CustomerId(jwt.getSubject()), cursor, PageSizes.clamp(size));
        var items = page.items().stream().map(OrderSummaryResponse::from).toList();
        return new CursorPage<>(items, new CursorPage.Info(items.size(), page.nextCursor(), page.nextCursor() != null));
    }

    /** 201 Created with Location: /api/orders/{id}. The order always belongs to the caller. */
    @PostMapping
    ResponseEntity<PlacedResponse> place(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PlaceOrderRequest request) {
        Map<String, Integer> quantities = request.lines().stream()
                .collect(Collectors.toMap(PlaceOrderRequest.Line::sku, PlaceOrderRequest.Line::quantity, Integer::sum));   // same SKU twice: add up
        var id = placeOrder.place(new PlaceOrderCommand(new CustomerId(jwt.getSubject()), quantities));   // the token's sub, never the body
        return ResponseEntity.created(URI.create("/api/orders/" + id.value())).body(new PlacedResponse(id.value()));
    }
}