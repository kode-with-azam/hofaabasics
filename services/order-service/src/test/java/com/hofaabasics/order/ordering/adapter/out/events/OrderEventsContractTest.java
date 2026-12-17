package com.hofaabasics.order.ordering.adapter.out.events;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.OrderLine;
import com.hofaabasics.order.ordering.domain.OrderPlaced;
import com.hofaabasics.platform.money.Money;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import tools.jackson.databind.json.JsonMapper;

class OrderEventsContractTest {

    private static final Path CONTRACTS = Path.of("../../contracts/events/order-service");   // tests run in services/order-service

    @Test
    void orderPlacedStillHonoursContractV1() throws Exception {
        UUID orderId = UUID.fromString("015092eb-e7bc-4ca5-b24e-be026e551e81");
        var event = new OrderPlaced(new OrderId(orderId), new CustomerId("alice-sub"), Money.ofCents(139898), List.of(
                new OrderLine("LAP-001", 1, Money.ofCents(129900)),
                new OrderLine("MOU-001", 2, Money.ofCents(4999))));

        var envelope = new OrderEvents().toEnvelope(event,
                UUID.fromString("8b8f1c0e-0000-4000-8000-000000000001"), Instant.parse("2026-12-16T22:36:39Z"));
        String actual = JsonMapper.builder().build().writeValueAsString(envelope);

        String contract = Files.readString(CONTRACTS.resolve("OrderPlaced.v1.example.json"));
        JSONAssert.assertEquals(contract, actual, JSONCompareMode.LENIENT);   // added fields pass; renamed or removed ones fail
    }
}