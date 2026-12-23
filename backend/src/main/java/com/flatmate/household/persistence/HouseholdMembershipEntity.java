package com.flatmate.household.persistence;

import com.flatmate.identity.persistence.UserEntity;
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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "household_membership",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_membership_household_user",
                columnNames = {"household_id", "user_id"}))
public class HouseholdMembershipEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "household_id", nullable = false)
    private HouseholdEntity household;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private HouseholdRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private MembershipStatus status;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @Column(name = "left_at")
    private Instant leftAt;

    protected HouseholdMembershipEntity() {
    }

    public HouseholdMembershipEntity(HouseholdEntity household, UserEntity user,
                                     HouseholdRole role) {
        this.id = UUID.randomUUID();
        this.household = household;
        this.user = user;
        this.role = role;
        this.status = MembershipStatus.ACTIVE;
        this.joinedAt = Instant.now();
    }

    public void close(MembershipStatus status, Instant leftAt) {
        if (status == MembershipStatus.ACTIVE) {
            throw new IllegalArgumentException("A closed membership cannot be active.");
        }
        this.status = status;
        this.leftAt = leftAt;
    }

    public UUID getId() {
        return id;
    }

    public HouseholdEntity getHousehold() {
        return household;
    }

    public UserEntity getUser() {
        return user;
    }

    public HouseholdRole getRole() {
        return role;
    }

    public MembershipStatus getStatus() {
        return status;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public Instant getLeftAt() {
        return leftAt;
    }
}
