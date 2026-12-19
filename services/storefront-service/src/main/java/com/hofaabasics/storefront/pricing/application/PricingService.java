package com.hofaabasics.storefront.pricing.application;

import com.hofaabasics.platform.money.Money;
import com.hofaabasics.storefront.pricing.PriceQueries;
import com.hofaabasics.storefront.pricing.domain.port.in.GetPrices;
import com.hofaabasics.platform.aop.AuditedAction;
import com.hofaabasics.storefront.pricing.domain.port.in.SetListPrice;
import com.hofaabasics.storefront.pricing.domain.port.out.PriceBook;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PricingService implements PriceQueries, GetPrices, SetListPrice {
    private final PriceBook book;
    private final Clock clock = Clock.systemUTC();

    PricingService(PriceBook book) { this.book = book; }

    @Override @Transactional(readOnly = true)
    public Map<String, Money> current(Set<String> skus) {
        return book.currentPrices(skus, clock.instant());
    }

    @Override @Transactional(readOnly = true)
    public Optional<Money> currentPrice(String sku) {           // the module API other modules use (the cart, later)
        return Optional.ofNullable(current(Set.of(sku)).get(sku));
    }

    @Override @Transactional
    @AuditedAction(action = "PRICE_CHANGED", resourceType = "price", resourceId = "#sku")
    public void set(String sku, long listCents) {
        if (listCents <= 0) throw new IllegalArgumentException("listCents must be positive");   // the controller validates first
        book.setListPrice(sku, listCents);
    }
}