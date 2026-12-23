package com.flatmate.expense.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ExpensePayerRepository
        extends JpaRepository<ExpensePayerEntity, UUID> {

    @Query("""
            select payer
            from ExpensePayerEntity payer
            join fetch payer.membership
            where payer.expense.id = :expenseId
            order by payer.membership.id
            """)
    List<ExpensePayerEntity> findByExpenseId(@Param("expenseId") UUID expenseId);
}
