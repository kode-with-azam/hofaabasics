package com.hofaabasics.storefront.users.adapter.out.persistence;

import com.hofaabasics.platform.data.AuditedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** users.customer. default_address and the soft-delete columns are not mapped yet; ddl validation only checks mapped columns. */
@Entity
@Table(schema = "users", name = "customer")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class CustomerEntity extends AuditedEntity {
    @Id private String id;              // the token's sub
    private String displayName;
    private String email;
    @Version private Long version;
}