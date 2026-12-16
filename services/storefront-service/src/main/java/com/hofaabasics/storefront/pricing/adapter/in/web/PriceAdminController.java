package com.hofaabasics.storefront.pricing.adapter.in.web;

import com.hofaabasics.storefront.pricing.domain.port.in.SetListPrice;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PriceAdminController {
    private final SetListPrice setListPrice;

    PriceAdminController(SetListPrice setListPrice) { this.setListPrice = setListPrice; }

    @PutMapping("/api/admin/prices/{sku}")
    ResponseEntity<Void> put(@PathVariable @Pattern(regexp = "[A-Z0-9][A-Z0-9-]{2,39}") String sku,
                             @Valid @RequestBody PriceRequest body) {
        setListPrice.set(sku, body.listCents());
        return ResponseEntity.noContent().build();
    }

    record PriceRequest(@Positive @Max(100_000_000) long listCents) {}   // at most $1,000,000.00
}