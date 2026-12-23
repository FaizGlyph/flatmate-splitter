package com.flatmate.financial.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SettlementRepository
        extends JpaRepository<SettlementEntity, UUID> {

    @EntityGraph(attributePaths = {"payerMembership", "recipientMembership"})
    Page<SettlementEntity> findByHouseholdId(UUID householdId, Pageable pageable);
}
