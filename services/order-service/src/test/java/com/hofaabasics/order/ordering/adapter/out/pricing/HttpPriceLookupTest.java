package com.hofaabasics.order.ordering.adapter.out.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import org.springframework.web.util.UriComponentsBuilder;
import static org.hamcrest.Matchers.startsWith;

import com.hofaabasics.platform.money.Money;
import com.hofaabasics.platform.web.CorrelationIdPropagation;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class HttpPriceLookupTest {

    private final RestClient.Builder builder = RestClient.builder()
            .baseUrl("http://storefront")
            .requestInterceptor(new CorrelationIdPropagation());
    private final MockRestServiceServer storefront = MockRestServiceServer.bindTo(builder).build();
    private final HttpPriceLookup lookup = new HttpPriceLookup(builder.build());

    @AfterEach void clearMdc() { MDC.clear(); }

    @Test
    void oneCallReturnsThePricesOfKnownSkus() {
        storefront.expect(requestTo(startsWith("http://storefront/api/prices")))
        .andExpect(request -> assertThat(UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams().get("sku"))
        .containsExactlyInAnyOrder("LAP-001", "NOPE-001"))
                  .andRespond(withSuccess("{\"currency\":\"CAD\",\"prices\":{\"LAP-001\":129900}}", MediaType.APPLICATION_JSON));

        var prices = lookup.currentPrices(Set.of("LAP-001", "NOPE-001"));

        assertThat(prices).containsExactly(java.util.Map.entry("LAP-001", Money.ofCents(129900)));   // unknown SKU absent
        storefront.verify();
    }

    @Test
    void theCorrelationIdTravelsWithTheCall() {
        MDC.put("correlationId", "checkout-test-0001");
        storefront.expect(requestTo(startsWith("http://storefront/api/prices")))
                  .andExpect(header("X-Correlation-Id", "checkout-test-0001"))
                  .andRespond(withSuccess("{\"currency\":\"CAD\",\"prices\":{}}", MediaType.APPLICATION_JSON));

        lookup.currentPrices(Set.of("LAP-001"));

        storefront.verify();
    }

    @Test
    void aStorefrontErrorBecomesPricingUnavailable() {
        storefront.expect(requestTo(startsWith("http://storefront/api/prices"))).andRespond(withServerError());

        assertThatThrownBy(() -> lookup.currentPrices(Set.of("LAP-001"))).isInstanceOf(PricingUnavailable.class);
    }

    @Test
    void noSkusMeansNoCall() {
        assertThat(lookup.currentPrices(Set.of())).isEmpty();
        storefront.verify();                       // no request was expected, and none was made
    }
}