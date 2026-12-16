package com.hofaabasics.order.ordering.adapter.out.pricing;

import com.hofaabasics.order.ordering.domain.port.out.PriceLookup;
import com.hofaabasics.platform.money.Money;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Current prices from storefront-service's pricing API, one call per order. Phase 7 adds retry and a circuit breaker. */
@Component
class HttpPriceLookup implements PriceLookup {
    private final RestClient storefront;

    HttpPriceLookup(RestClient storefrontClient) { this.storefront = storefrontClient; }

    @Override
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

    /** storefront's response: {"currency":"CAD","prices":{"LAP-001":129900}} */
    record PricesResponse(String currency, Map<String, Long> prices) {}
}