package com.hofaabasics.storefront.pricing.adapter.in.web;

import com.hofaabasics.storefront.pricing.domain.port.in.GetPrices;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public: GET /api/prices is in hofaa.security.public-get-paths. Prices are never cached (Step 5.2). */
@RestController
class PriceController {
    private final GetPrices getPrices;

    PriceController(GetPrices getPrices) { this.getPrices = getPrices; }

    @GetMapping("/api/prices")
    PricesResponse prices(@RequestParam("sku") @Size(min = 1, max = 100)
                          List<@Pattern(regexp = "[A-Z0-9][A-Z0-9-]{2,39}") String> skus) {
        var cents = new TreeMap<String, Long>();
        getPrices.current(new LinkedHashSet<>(skus)).forEach((sku, money) -> cents.put(sku, money.cents()));
        return new PricesResponse("CAD", cents);
    }

    record PricesResponse(String currency, Map<String, Long> prices) {}
}