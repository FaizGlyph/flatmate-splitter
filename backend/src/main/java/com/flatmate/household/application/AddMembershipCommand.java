package com.flatmate.household.application;

import com.flatmate.household.persistence.HouseholdRole;

import java.util.UUID;

public record AddMembershipCommand(UUID householdId, UUID userId,
                                   HouseholdRole role) {
}
