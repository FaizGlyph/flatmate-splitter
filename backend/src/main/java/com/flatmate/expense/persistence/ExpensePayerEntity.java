package com.flatmate.expense.persistence;

import com.flatmate.household.persistence.HouseholdMembershipEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "expense_payer",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_expense_payer_expense_membership",
                columnNames = {"expense_id", "membership_id"}))
public class ExpensePayerEntity {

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

    protected ExpensePayerEntity() {
    }

    public ExpensePayerEntity(ExpenseEntity expense,
                              HouseholdMembershipEntity membership,
                              BigDecimal amount) {
        this.id = UUID.randomUUID();
        this.expense = expense;
        this.membership = membership;
        this.amount = amount;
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
}
