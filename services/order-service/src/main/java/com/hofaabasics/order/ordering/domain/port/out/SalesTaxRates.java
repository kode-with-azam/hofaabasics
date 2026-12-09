package com.hofaabasics.order.ordering.domain.port.out;

import com.hofaabasics.order.ordering.domain.SalesTax;
import java.time.LocalDate;
import java.util.List;

/** The taxes that applied in a province on a given day: one row (HST or GST) or two (GST + PST/QST/RST). */
public interface SalesTaxRates {
    List<SalesTax> inForce(String province, LocalDate on);
}