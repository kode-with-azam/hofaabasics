package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import com.hofaabasics.platform.money.Money;
import com.hofaabasics.storefront.pricing.domain.port.out.PriceBook;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Current price = active promotion, else the row's sale price, else its list price. */
@Component
class JpaPriceBook implements PriceBook {
    private final PriceJpaRepository prices;
    private final PromotionJpaRepository promotions;

    JpaPriceBook(PriceJpaRepository prices, PromotionJpaRepository promotions) {
        this.prices = prices;
        this.promotions = promotions;
    }

    @Override
    public Map<String, Money> currentPrices(Set<String> skus, Instant at) {
        Map<String, Long> promoCents = promotions.findActiveIn(skus, at).stream()     // at most one per SKU (exclusion constraint)
                .collect(Collectors.toMap(PromotionEntity::getSku, PromotionEntity::getSaleCents));
        Map<String, Money> result = new HashMap<>();
        for (PriceEntity p : prices.findBySkuIn(skus)) {
            long cents = promoCents.getOrDefault(p.getSku(),
                    p.getSaleCents() != null ? p.getSaleCents() : p.getListCents());
            result.put(p.getSku(), Money.ofCents(cents));
        }
        return result;                                    // two queries for the whole set, never one per SKU
    }

    @Override
    public void setListPrice(String sku, long listCents) {
        PriceEntity p = prices.findBySku(sku).orElseGet(() -> PriceEntity.create(sku, listCents));
        p.changeListCents(listCents);
        prices.save(p);
    }
}