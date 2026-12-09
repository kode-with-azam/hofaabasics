package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

/** One row per Envers revision: who made the change, when, in which shop. */
@Entity
@Table(schema = "pricing", name = "revinfo")
@RevisionEntity(ActorRevisionListener.class)
@Getter
class RevisionInfo {
    // Name the sequence and its schema explicitly; the default would be "revision_info_seq" in the default schema
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "revinfo_seq")
    @SequenceGenerator(name = "revinfo_seq", schema = "pricing", sequenceName = "revinfo_seq", allocationSize = 50)
    @RevisionNumber
    private long rev;

    @RevisionTimestamp
    private long revtstmp;

    @Setter(AccessLevel.PACKAGE) private String actor;
    @Setter(AccessLevel.PACKAGE) private String tenantId;
}