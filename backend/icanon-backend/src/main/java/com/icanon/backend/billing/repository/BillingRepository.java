package com.icanon.backend.billing.repository;

import com.icanon.backend.billing.entity.Billing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface BillingRepository extends JpaRepository<Billing, UUID> {
    @Query("SELECT b FROM Billing b WHERE b.customer.id = :customerId")
    Page<Billing> findByCustomerId(@Param("customerId") UUID customerId, Pageable pageable);
}
