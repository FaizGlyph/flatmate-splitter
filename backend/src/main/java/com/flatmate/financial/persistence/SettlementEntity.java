package com.flatmate.financial.persistence;

import com.flatmate.household.persistence.HouseholdEntity;
import com.flatmate.household.persistence.HouseholdMembershipEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "settlement")
public class SettlementEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "household_id", nullable = false)
    private HouseholdEntity household;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payer_membership_id", nullable = false)
    private HouseholdMembershipEntity payerMembership;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_membership_id", nullable = false)
    private HouseholdMembershipEntity recipientMembership;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SettlementStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(length = 1000)
    private String description;

    protected SettlementEntity() {
    }

    public SettlementEntity(HouseholdEntity household,
                            HouseholdMembershipEntity payerMembership,
                            HouseholdMembershipEntity recipientMembership,
                            BigDecimal amount, String currency, String description) {
        this.id = UUID.randomUUID();
        this.household = household;
        this.payerMembership = payerMembership;
        this.recipientMembership = recipientMembership;
        this.amount = amount;
        this.currency = currency;
        this.status = SettlementStatus.RECORDED;
        this.description = description;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public HouseholdEntity getHousehold() {
        return household;
    }

    public HouseholdMembershipEntity getPayerMembership() {
        return payerMembership;
    }

    public HouseholdMembershipEntity getRecipientMembership() {
        return recipientMembership;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public SettlementStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getDescription() {
        return description;
    }
}
