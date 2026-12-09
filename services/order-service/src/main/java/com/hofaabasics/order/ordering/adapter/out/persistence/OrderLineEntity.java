package com.hofaabasics.order.ordering.adapter.out.persistence;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

@Entity
@Table(schema = "orders", name = "order_lines")
@Getter @Setter(AccessLevel.PACKAGE) @NoArgsConstructor(access = AccessLevel.PROTECTED)
class OrderLineEntity {
    @Id private UUID id;
    @TenantId @Column(updatable = false) private String tenantId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id") private OrderEntity order;
    private String sku;
    private int quantity;
    private long unitCents;
}