package com.hofaabasics.order;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTest {
    @Test
    void boundariesHold() {
        ApplicationModules.of(OrderServiceApplication.class).verify();
    }
}