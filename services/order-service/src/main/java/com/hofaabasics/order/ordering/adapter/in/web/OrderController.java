package com.hofaabasics.order.ordering.adapter.in.web;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.OrderSummary;
import com.hofaabasics.order.ordering.domain.port.in.GetMyOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.in.ListMyOrdersUseCase;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderOnceUseCase;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderCommand;
import com.hofaabasics.platform.web.CursorPage;
import com.hofaabasics.platform.web.PageSizes;

import java.time.Instant;
import java.util.UUID;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/api/orders")
class OrderController {

    record OrderSummaryResponse(UUID id, String status, long totalCents, Instant placedAt) {
        static OrderSummaryResponse from(OrderSummary s) {
            return new OrderSummaryResponse(s.id().value(), s.status().name(), s.total().cents(), s.placedAt());
        }
    }

    record PlacedResponse(UUID id) {}
    record LineResponse(String sku, int quantity, long unitPriceCents, long subtotalCents) {}
    record OrderResponse(UUID id, String status, long totalCents, String cancelReason, List<LineResponse> lines) {
        static OrderResponse from(Order o) {
            var lines = o.lines().stream()
                    .map(l -> new LineResponse(l.sku(), l.quantity(), l.unitPrice().cents(), l.subtotal().cents()))
                    .toList();
            return new OrderResponse(o.id().value(), o.status().name(), o.total().cents(), o.cancelReason(), lines);
        }
    }

    private final ListMyOrdersUseCase listMyOrders;
    private final PlaceOrderOnceUseCase placeOrderOnce;
    private final GetMyOrderUseCase getMyOrder;

    OrderController(ListMyOrdersUseCase listMyOrders, PlaceOrderOnceUseCase placeOrderOnce, GetMyOrderUseCase getMyOrder) {
        this.listMyOrders = listMyOrders;
        this.placeOrderOnce = placeOrderOnce;
        this.getMyOrder = getMyOrder;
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

    /** 201 Created with Location: /api/orders/{id}. Same Idempotency-Key + same body = the same order, replayed. */
    @PostMapping
    ResponseEntity<PlacedResponse> place(@AuthenticationPrincipal Jwt jwt,
                                            @RequestHeader("Idempotency-Key") @Pattern(regexp = "[A-Za-z0-9-]{8,64}") String idempotencyKey,
                                            @Valid @RequestBody PlaceOrderRequest request) {
        Map<String, Integer> quantities = request.lines().stream()
                .collect(Collectors.toMap(PlaceOrderRequest.Line::sku, PlaceOrderRequest.Line::quantity, Integer::sum));
        var placed = placeOrderOnce.place(new PlaceOrderCommand(new CustomerId(jwt.getSubject()), quantities), idempotencyKey);
        return ResponseEntity.created(URI.create("/api/orders/" + placed.orderId().value()))
                .header("Idempotent-Replayed", String.valueOf(placed.replayed()))
                .body(new PlacedResponse(placed.orderId().value()));
    }

    /** The order that POST's Location header points to. Someone else's order is a 404, never a 403. */
    @GetMapping("/{id}")
    OrderResponse one(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return OrderResponse.from(getMyOrder.get(new CustomerId(jwt.getSubject()), new OrderId(id)));
    }

    
}