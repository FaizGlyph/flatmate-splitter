package com.flatmate.household.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdMembershipRepository
        extends JpaRepository<HouseholdMembershipEntity, UUID> {

    Optional<HouseholdMembershipEntity> findByHouseholdIdAndUserId(
            UUID householdId, UUID userId);

    boolean existsByHouseholdIdAndUserId(UUID householdId, UUID userId);

    @Query("""
            select membership
            from HouseholdMembershipEntity membership
            join fetch membership.user
            where membership.household.id = :householdId
              and membership.status = :status
            order by membership.joinedAt
            """)
    List<HouseholdMembershipEntity> findActiveByHousehold(
            @Param("householdId") UUID householdId,
            @Param("status") MembershipStatus status);
}
