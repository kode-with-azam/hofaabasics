package com.hofaabasics.storefront.users.adapter.out.persistence;

import com.hofaabasics.platform.tenant.TenantContext;
import com.hofaabasics.storefront.users.domain.Profile;
import com.hofaabasics.storefront.users.domain.port.out.Profiles;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class JpaProfiles implements Profiles {

    private final CustomerJpaRepository customers;

    JpaProfiles(CustomerJpaRepository customers) { this.customers = customers; }

    @Override
    @Transactional
    public Profile findOrCreate(Profile fromToken) {
        // If another request is inserting the same id right now, Postgres makes this INSERT wait for it,
        // then does nothing; the SELECT below then sees that request's row. Either way: exactly one row.
        customers.insertIfAbsent(fromToken.subject(), TenantContext.current(), fromToken.displayName(), fromToken.email());
        var row = customers.findById(fromToken.subject()).orElseThrow();
        return new Profile(row.getId(), row.getDisplayName(), row.getEmail());
    }
}