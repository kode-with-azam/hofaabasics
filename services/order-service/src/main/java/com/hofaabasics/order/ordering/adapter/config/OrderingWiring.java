package com.hofaabasics.order.ordering.adapter.config;

import com.hofaabasics.order.ordering.application.PlaceOrderService;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.out.EventPublisher;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import com.hofaabasics.order.ordering.domain.port.out.PriceLookup;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** PlaceOrderService stays free of Spring annotations so its unit test can build it by hand; this wires it for the app. */
@Configuration
class OrderingWiring {
    @Bean
    PlaceOrderUseCase placeOrderUseCase(OrderRepository orders, PriceLookup prices, EventPublisher events) {
        return new PlaceOrderService(orders, prices, events);
    }
}