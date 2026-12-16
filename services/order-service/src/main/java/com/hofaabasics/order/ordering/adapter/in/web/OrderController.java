package com.hofaabasics.order.ordering.adapter.in.web;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.OrderSummary;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.in.GetMyOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.in.ListMyOrdersUseCase;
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
    private final PlaceOrderUseCase placeOrder;
    private final GetMyOrderUseCase getMyOrder;

    OrderController(ListMyOrdersUseCase listMyOrders, PlaceOrderUseCase placeOrder, GetMyOrderUseCase getMyOrder) {
        this.listMyOrders = listMyOrders;
        this.placeOrder = placeOrder;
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

    /** 201 Created with Location: /api/orders/{id}. The order always belongs to the caller. */
    @PostMapping
    ResponseEntity<PlacedResponse> place(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PlaceOrderRequest request) {
        Map<String, Integer> quantities = request.lines().stream()
                .collect(Collectors.toMap(PlaceOrderRequest.Line::sku, PlaceOrderRequest.Line::quantity, Integer::sum));   // same SKU twice: add up
        var id = placeOrder.place(new PlaceOrderCommand(new CustomerId(jwt.getSubject()), quantities));   // the token's sub, never the body
        return ResponseEntity.created(URI.create("/api/orders/" + id.value())).body(new PlacedResponse(id.value()));
    }

    /** The order that POST's Location header points to. Someone else's order is a 404, never a 403. */
    @GetMapping("/{id}")
    OrderResponse one(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return OrderResponse.from(getMyOrder.get(new CustomerId(jwt.getSubject()), new OrderId(id)));
    }
}