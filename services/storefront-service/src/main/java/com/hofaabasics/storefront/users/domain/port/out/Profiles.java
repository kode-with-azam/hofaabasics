package com.hofaabasics.storefront.users.domain.port.out;

import com.hofaabasics.storefront.users.domain.Profile;

public interface Profiles {
    /** Returns the stored profile, creating it from the token's data on the first call. Safe to call concurrently. */
    Profile findOrCreate(Profile fromToken);
}