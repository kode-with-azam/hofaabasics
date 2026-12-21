package com.hofaabasics.order.ordering.adapter.out.pricing;

import com.hofaabasics.order.ordering.domain.port.out.PriceLookup;
import com.hofaabasics.platform.money.Money;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Current prices from storefront-service's pricing API, one call per order. Phase 7: bulkhead (7.5); circuit breaker in 7.7. */
@Component
class HttpPriceLookup implements PriceLookup {
    private final RestClient storefront;

    HttpPriceLookup(RestClient storefrontClient) { this.storefront = storefrontClient; }

    @Override
    @Bulkhead(name = "storefrontPricing", fallbackMethod = "storefrontBusy")    // Step 7.5: at most 10 lookups in flight
    public Map<String, Money> currentPrices(Set<String> skus) {
        if (skus.isEmpty()) return Map.of();
        PricesResponse response = storefront.get()
                .uri(b -> b.path("/api/prices").queryParam("sku", skus.toArray()).build())
                .retrieve()
                .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> { throw new PricingUnavailable(); })
                .body(PricesResponse.class);
        Map<String, Money> prices = new HashMap<>();
        if (response != null && response.prices() != null) {
            response.prices().forEach((sku, cents) -> prices.put(sku, Money.ofCents(cents)));
        }
        return prices;                         // unknown SKUs are absent; PlaceOrderService turns them into UnknownProduct
    }

    /** Step 7.5: the bulkhead is full. Fail fast with the same 503 as "storefront down", instead of piling more onto it. */
    Map<String, Money> storefrontBusy(Set<String> skus, BulkheadFullException full) {
        throw new PricingUnavailable();
    }

    /** storefront's response: {"currency":"CAD","prices":{"LAP-001":129900}} */
    record PricesResponse(String currency, Map<String, Long> prices) {}
}