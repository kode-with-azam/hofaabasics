package com.hofaabasics.storefront.pricing.adapter.out.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class PriceHistoryReader {

    record PriceRevision(long rev, Instant at, String actor, long listCents, boolean deleted) {}

    @PersistenceContext private EntityManager em;

    /** Every version of one price, oldest first. */
    @Transactional(readOnly = true)
    List<PriceRevision> history(UUID id) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = AuditReaderFactory.get(em).createQuery()
                .forRevisionsOfEntity(PriceEntity.class, false, true)   // each row: [entity, revision, type]
                .add(AuditEntity.id().eq(id))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();
        return rows.stream().map(r -> {
            var price = (PriceEntity) r[0];
            var rev = (RevisionInfo) r[1];
            return new PriceRevision(rev.getRev(), Instant.ofEpochMilli(rev.getRevtstmp()), rev.getActor(),
                    price.getListCents(), price.getDeletedAt() != null);
        }).toList();
    }

    /** "What was the list price at that moment?" Empty if the price did not exist yet. */
    @Transactional(readOnly = true)
    Optional<Long> listCentsAt(UUID id, Instant when) {
        return Optional.ofNullable(AuditReaderFactory.get(em).find(PriceEntity.class, id, Date.from(when)))
                .map(PriceEntity::getListCents);
    }
}