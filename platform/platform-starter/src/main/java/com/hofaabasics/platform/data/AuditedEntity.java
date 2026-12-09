package com.hofaabasics.platform.data;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.Getter;
import org.hibernate.annotations.TenantId;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** The standard columns of every business table (Step 2.6). Entities extend this; nobody sets these by hand. */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
public abstract class AuditedEntity {
    @TenantId @Column(updatable = false) private String tenantId;   // written on insert, added to every query
    @CreatedDate @Column(updatable = false) private Instant createdAt;
    @CreatedBy @Column(updatable = false) private String createdBy;
    @LastModifiedDate private Instant updatedAt;
    @LastModifiedBy private String updatedBy;
}