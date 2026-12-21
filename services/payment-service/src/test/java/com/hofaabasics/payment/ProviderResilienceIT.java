package com.hofaabasics.payment;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway.ChargeResult;
import com.hofaabasics.payment.charging.domain.port.out.ProviderUnavailable;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.HttpClientErrorException;

/** Step 7.8b: the real gateway, its real annotations and real config, against a WireMock provider we can break per test. */
@SpringBootTest(properties = {
        "PAYMENT_DB_PASSWORD=not-used-in-tests",
        "hofaa.clients.payment-provider.read-timeout=1s"})   // shorter than production's 5 s so the slow test is quick
@Import(TestcontainersConfiguration.class)
class ProviderResilienceIT {

    @RegisterExtension
    static WireMockExtension provider = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    @DynamicPropertySource
    static void pointPaymentAtWireMock(DynamicPropertyRegistry registry) {
        registry.add("hofaa.clients.payment-provider.base-url", provider::baseUrl);
    }

    @Autowired PaymentGateway gateway;
    @Autowired CircuitBreakerRegistry circuits;

    @BeforeEach
    void freshProviderAndClosedCircuit() {
        provider.resetAll();                                            // stubs, scenarios and the request journal
        circuits.circuitBreaker("paymentProvider").reset();             // every test starts CLOSED with no history
    }

    private ChargeResult charge(UUID orderId) {
        return gateway.charge(orderId, "CAD", 4999);
    }

    private int callsToProvider() {
        return provider.findAll(postRequestedFor(urlEqualTo("/v1/charges"))).size();
    }

    @Test
    void aBlipIsAbsorbedByTheInnerRetryAndTheIdempotencyKeyIsSent() {
        provider.stubFor(post("/v1/charges").inScenario("blip").whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(503)).willSetStateTo("recovered"));
        provider.stubFor(post("/v1/charges").inScenario("blip").whenScenarioStateIs("recovered")
                .willReturn(okJson("{\"id\":\"ch_1\",\"status\":\"succeeded\"}")));
        UUID orderId = UUID.randomUUID();

        assertThat(charge(orderId).status()).isEqualTo("SUCCEEDED");

        provider.verify(2, postRequestedFor(urlEqualTo("/v1/charges"))
                .withHeader("Idempotency-Key", equalTo(orderId.toString())));   // both tries carry the same key
    }

    @Test
    void aSlowProviderTimesOutAndIsNotRetriedInside() {
        provider.stubFor(post("/v1/charges").willReturn(okJson("{\"id\":\"ch_2\",\"status\":\"succeeded\"}").withFixedDelay(1500)));
        long start = System.nanoTime();

        assertThatThrownBy(() -> charge(UUID.randomUUID())).isInstanceOf(ProviderUnavailable.class);

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(3));
        assertThat(callsToProvider()).isEqualTo(1);                    // it may have charged: the job retries later, not us now
    }

    @Test
    void aDownProviderIsRetriedThenReportedUnavailable() {
        provider.stubFor(post("/v1/charges").willReturn(aResponse().withStatus(503)));

        assertThatThrownBy(() -> charge(UUID.randomUUID())).isInstanceOf(ProviderUnavailable.class);

        assertThat(callsToProvider()).isEqualTo(3);                    // max-attempts: 3
    }

    @Test
    void ourOwnBadRequestStaysLoudAndIsNotRetried() {
        provider.stubFor(post("/v1/charges").willReturn(aResponse().withStatus(400)));

        assertThatThrownBy(() -> charge(UUID.randomUUID())).isInstanceOf(HttpClientErrorException.BadRequest.class);

        assertThat(callsToProvider()).isEqualTo(1);
    }

    @Test
    void anOpenCircuitStopsCallingTheProvider() {
        provider.stubFor(post("/v1/charges").willReturn(aResponse().withStatus(503)));
        assertThatThrownBy(() -> charge(UUID.randomUUID())).isInstanceOf(ProviderUnavailable.class);
        assertThatThrownBy(() -> charge(UUID.randomUUID())).isInstanceOf(ProviderUnavailable.class);
        assertThat(circuits.circuitBreaker("paymentProvider").getState()).isEqualTo(CircuitBreaker.State.OPEN);
        int callsBefore = callsToProvider();

        assertThatThrownBy(() -> charge(UUID.randomUUID()))
                .isInstanceOf(ProviderUnavailable.class)
                .hasCauseInstanceOf(CallNotPermittedException.class);

        assertThat(callsToProvider()).isEqualTo(callsBefore);         // refused without touching the provider
    }

    @Test
    void theBulkheadRefusesCallsBeyondFiveAtOnce() throws Exception {
        provider.stubFor(post("/v1/charges").willReturn(okJson("{\"id\":\"ch_3\",\"status\":\"succeeded\"}").withFixedDelay(600)));
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<ChargeResult>> calls = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            calls.add(pool.submit(() -> { go.await(); return charge(UUID.randomUUID()); }));
        }

        go.countDown();                                                // all 10 start together
        int refused = 0;
        for (Future<ChargeResult> call : calls) {
            try {
                call.get();
            } catch (java.util.concurrent.ExecutionException e) {
                if (e.getCause() instanceof ProviderUnavailable u && u.getCause() instanceof BulkheadFullException) refused++;
            }
        }
        pool.shutdown();

        assertThat(refused).isGreaterThan(0);                          // 5 slots, no waiting: the rest are refused at once
        assertThat(callsToProvider()).isLessThanOrEqualTo(10 - refused);
    }
}