package com.flatmate.expense.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ExpenseAllocationRepository
        extends JpaRepository<ExpenseAllocationEntity, UUID> {

    @Query("""
            select allocation
            from ExpenseAllocationEntity allocation
            join fetch allocation.membership
            where allocation.expense.id = :expenseId
            order by allocation.membership.id
            """)
    List<ExpenseAllocationEntity> findByExpenseId(
            @Param("expenseId") UUID expenseId);
}
