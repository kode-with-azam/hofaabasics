package com.hofaabasics.storefront.users;

import java.util.Optional;

public interface CustomerQueries {
    Optional<CustomerView> byId(String customerId);
}