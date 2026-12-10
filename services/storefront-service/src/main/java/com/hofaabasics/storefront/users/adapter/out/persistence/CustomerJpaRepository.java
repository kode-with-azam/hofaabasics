package com.hofaabasics.storefront.users.adapter.out.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface CustomerJpaRepository extends Repository<CustomerEntity, String> {

    Optional<CustomerEntity> findById(String id);

    // Insert first and let the primary key decide (Step 2.10). If the row exists, nothing happens and nothing fails.
    // Native SQL skips JPA auditing, so created_by and updated_by are set here: a customer creates their own profile.
    // created_at, updated_at and version take the table's defaults.
    @Modifying
    @Query(value = """
            INSERT INTO users.customer (id, tenant_id, display_name, email, created_by, updated_by)
            VALUES (:id, :tenant, :name, :email, :id, :id)
            ON CONFLICT (id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") String id, @Param("tenant") String tenant,
                       @Param("name") String name, @Param("email") String email);
}