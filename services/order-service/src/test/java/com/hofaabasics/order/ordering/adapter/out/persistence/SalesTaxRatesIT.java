package com.hofaabasics.order.ordering.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hofaabasics.order.ordering.domain.SalesTax;
import com.hofaabasics.order.ordering.domain.port.out.SalesTaxRates;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@Testcontainers
class SalesTaxRatesIT {

    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));

    static final LocalDate TODAY = LocalDate.of(2026, 12, 9);

    @Autowired SalesTaxRates rates;
    @Autowired JdbcTemplate jdbc;

    private static BigDecimal pct(String fraction) { return new BigDecimal(fraction); }

    @Test
    void ontarioHasOneHarmonizedTax() {
        assertThat(rates.inForce("ON", TODAY)).containsExactly(new SalesTax("HST", pct("0.13000")));
    }

    @Test
    void quebecChargesGstAndQst() {
        assertThat(rates.inForce("QC", TODAY))
                .containsExactly(new SalesTax("GST", pct("0.05000")), new SalesTax("QST", pct("0.09975")));
    }

    @Test
    void albertaChargesGstOnly() {
        assertThat(rates.inForce("AB", TODAY)).containsExactly(new SalesTax("GST", pct("0.05000")));
    }

    @Test
    void novaScotiaUsesTheRateOfTheDayOfTheSale() {
        assertThat(rates.inForce("NS", LocalDate.of(2025, 3, 31))).containsExactly(new SalesTax("HST", pct("0.15000")));
        assertThat(rates.inForce("NS", LocalDate.of(2025, 4, 1))).containsExactly(new SalesTax("HST", pct("0.14000")));
    }

    @Test
    void everyProvinceAndTerritoryHasExactlyOneGstOrHst() {
        Integer provinces = jdbc.queryForObject("""
                SELECT count(*) FROM orders.sales_tax_rate
                 WHERE tax IN ('GST','HST') AND daterange(valid_from, valid_to) @> DATE '2026-12-09'
                """, Integer.class);
        assertThat(provinces).isEqualTo(13);
    }

    @Test
    void anOverlappingRateIsRefused() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO orders.sales_tax_rate (province, tax, rate, valid_from, valid_to, source)
                VALUES ('NS', 'HST', 0.12000, '2026-01-01', NULL, 'test')
                """))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_sales_tax_rate_no_overlap");
    }
}