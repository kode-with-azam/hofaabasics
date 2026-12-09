package com.hofaabasics.order.ordering.adapter.out.persistence;

import com.hofaabasics.order.ordering.domain.SalesTax;
import com.hofaabasics.order.ordering.domain.port.out.SalesTaxRates;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class JdbcSalesTaxRates implements SalesTaxRates {

    private final JdbcClient jdbc;

    JdbcSalesTaxRates(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public List<SalesTax> inForce(String province, LocalDate on) {
        return jdbc.sql("""
                SELECT tax, rate FROM orders.sales_tax_rate
                 WHERE province = :province
                   AND daterange(valid_from, valid_to) @> CAST(:on AS date)   -- the range contains that day
                 ORDER BY tax
                """)
                .param("province", province)
                .param("on", on)
                .query((rs, row) -> new SalesTax(rs.getString("tax"), rs.getBigDecimal("rate")))
                .list();
    }
}