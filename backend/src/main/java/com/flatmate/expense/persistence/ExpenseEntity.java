package com.flatmate.expense.persistence;

import com.flatmate.household.persistence.HouseholdEntity;
import com.flatmate.household.persistence.HouseholdMembershipEntity;
import com.flatmate.financial.domain.expense.SplitMethod;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "expense")
public class ExpenseEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "household_id", nullable = false)
    private HouseholdEntity household;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ExpenseCategory category;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_membership_id", nullable = false)
    private HouseholdMembershipEntity createdByMembership;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ExpenseStatus status;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "expense", cascade = CascadeType.ALL,
            orphanRemoval = true)
    private final Set<ExpensePayerEntity> payers = new HashSet<>();

    @OneToMany(mappedBy = "expense", cascade = CascadeType.ALL,
            orphanRemoval = true)
    private final Set<ExpenseAllocationEntity> allocations = new HashSet<>();

    protected ExpenseEntity() {
    }

    public ExpenseEntity(HouseholdEntity household, String description,
                         BigDecimal amount, String currency,
                         ExpenseCategory category, LocalDate expenseDate,
                         HouseholdMembershipEntity createdByMembership) {
        this.id = UUID.randomUUID();
        this.household = household;
        this.description = description;
        this.amount = amount;
        this.currency = currency;
        this.category = category;
        this.expenseDate = expenseDate;
        this.createdByMembership = createdByMembership;
        this.status = ExpenseStatus.ACTIVE;
    }

    public void addPayer(HouseholdMembershipEntity membership, BigDecimal amount) {
        ExpensePayerEntity payer = new ExpensePayerEntity(this, membership, amount);
        payers.add(payer);
    }

    public void addAllocation(HouseholdMembershipEntity membership,
                              BigDecimal amount, SplitMethod splitMethod) {
        ExpenseAllocationEntity allocation =
                new ExpenseAllocationEntity(this, membership, amount, splitMethod);
        allocations.add(allocation);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public HouseholdEntity getHousehold() {
        return household;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public ExpenseCategory getCategory() {
        return category;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public HouseholdMembershipEntity getCreatedByMembership() {
        return createdByMembership;
    }

    public ExpenseStatus getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<ExpensePayerEntity> getPayers() {
        return List.copyOf(payers);
    }

    public List<ExpenseAllocationEntity> getAllocations() {
        return List.copyOf(allocations);
    }
}
