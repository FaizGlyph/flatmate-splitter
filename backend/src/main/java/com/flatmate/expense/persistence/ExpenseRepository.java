package com.flatmate.expense.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<ExpenseEntity, UUID> {

    @EntityGraph(attributePaths = {"household", "createdByMembership",
            "createdByMembership.user", "payers", "payers.membership",
            "allocations", "allocations.membership"})
    Optional<ExpenseEntity> findWithDetailsById(UUID id);

    @EntityGraph(attributePaths = {"createdByMembership", "payers",
            "allocations"})
    Page<ExpenseEntity> findByHouseholdId(UUID householdId, Pageable pageable);
}
