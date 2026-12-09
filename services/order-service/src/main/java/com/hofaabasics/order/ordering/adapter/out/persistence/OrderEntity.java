package com.hofaabasics.order.ordering.adapter.out.persistence;

import com.hofaabasics.order.ordering.domain.OrderStatus;
import com.hofaabasics.platform.data.AuditedEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(schema = "orders", name = "orders")
@Getter @Setter(AccessLevel.PACKAGE) @NoArgsConstructor(access = AccessLevel.PROTECTED)
class OrderEntity extends AuditedEntity {
    @Id private UUID id;
    private String customerId;
    @Enumerated(EnumType.STRING) private OrderStatus status;
    private long totalCents;
    @JdbcTypeCode(SqlTypes.CHAR) @Column(length = 3)
    private String currency = "CAD";          // CHAR(3) in V1__orders.sql
    private String cancelReason;
    @Version private Long version;          // optimistic locking: a lost update fails instead of overwriting

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLineEntity> lines = new ArrayList<>();
}