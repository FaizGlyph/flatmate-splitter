package com.flatmate.expense.persistence;

import com.flatmate.financial.domain.expense.SplitMethod;
import com.flatmate.household.persistence.HouseholdMembershipEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "expense_allocation",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_expense_allocation_expense_membership",
                columnNames = {"expense_id", "membership_id"}))
public class ExpenseAllocationEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id", nullable = false)
    private ExpenseEntity expense;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "membership_id", nullable = false)
    private HouseholdMembershipEntity membership;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "split_method", nullable = false, length = 32)
    private SplitMethod splitMethod;

    protected ExpenseAllocationEntity() {
    }

    public ExpenseAllocationEntity(ExpenseEntity expense,
                                   HouseholdMembershipEntity membership,
                                   BigDecimal amount, SplitMethod splitMethod) {
        this.id = UUID.randomUUID();
        this.expense = expense;
        this.membership = membership;
        this.amount = amount;
        this.splitMethod = splitMethod;
    }

    public UUID getId() {
        return id;
    }

    public ExpenseEntity getExpense() {
        return expense;
    }

    public HouseholdMembershipEntity getMembership() {
        return membership;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public SplitMethod getSplitMethod() {
        return splitMethod;
    }
}
