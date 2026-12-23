package com.flatmate.household.service;

import com.flatmate.household.application.AddMembershipCommand;
import com.flatmate.household.application.CreateHouseholdCommand;
import com.flatmate.household.persistence.HouseholdEntity;
import com.flatmate.household.persistence.HouseholdMembershipEntity;
import com.flatmate.household.persistence.HouseholdMembershipRepository;
import com.flatmate.household.persistence.HouseholdRepository;
import com.flatmate.household.persistence.MembershipStatus;
import com.flatmate.identity.persistence.UserEntity;
import com.flatmate.identity.persistence.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

@Service
public class HouseholdPersistenceService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public HouseholdPersistenceService(HouseholdRepository householdRepository,
                                       HouseholdMembershipRepository membershipRepository,
                                       UserRepository userRepository) {
        this.householdRepository = householdRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public HouseholdEntity createHousehold(CreateHouseholdCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        validateText(command.name(), "Household name", 120);
        validateOptionalText(command.description(), "Description", 1000);
        validateCurrency(command.defaultCurrency());
        validateTimezone(command.timezone());
        HouseholdEntity household = new HouseholdEntity(
                command.name().trim(),
                command.description() == null ? null : command.description().trim(),
                command.defaultCurrency().trim().toUpperCase(),
                command.timezone().trim());
        return householdRepository.save(household);
    }

    @Transactional
    public HouseholdMembershipEntity addMembership(AddMembershipCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        if (command.householdId() == null || command.userId() == null
                || command.role() == null) {
            throw new IllegalArgumentException(
                    "Household ID, user ID and role are required.");
        }
        if (membershipRepository.existsByHouseholdIdAndUserId(
                command.householdId(), command.userId())) {
            throw new IllegalArgumentException(
                    "User already has a household membership.");
        }
        HouseholdEntity household = householdRepository.findById(command.householdId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Household not found: " + command.householdId()));
        UserEntity user = userRepository.findById(command.userId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found: " + command.userId()));
        HouseholdMembershipEntity membership =
                new HouseholdMembershipEntity(household, user, command.role());
        return membershipRepository.save(membership);
    }

    @Transactional(readOnly = true)
    public HouseholdEntity getHousehold(UUID householdId) {
        return householdRepository.findById(householdId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Household not found: " + householdId));
    }

    @Transactional(readOnly = true)
    public HouseholdMembershipEntity getMembership(UUID membershipId) {
        return membershipRepository.findById(membershipId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Membership not found: " + membershipId));
    }

    private void validateText(String value, String name, int maximumLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required.");
        }
        if (value.trim().length() > maximumLength) {
            throw new IllegalArgumentException(
                    name + " exceeds " + maximumLength + " characters.");
        }
    }

    private void validateOptionalText(String value, String name, int maximumLength) {
        if (value != null && value.trim().length() > maximumLength) {
            throw new IllegalArgumentException(
                    name + " exceeds " + maximumLength + " characters.");
        }
    }

    private void validateCurrency(String currencyCode) {
        if (currencyCode == null || !currencyCode.matches("[A-Za-z]{3}")) {
            throw new IllegalArgumentException(
                    "Default currency must be a three-letter ISO code.");
        }
        try {
            Currency.getInstance(currencyCode.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Unknown currency: " + currencyCode, exception);
        }
    }

    private void validateTimezone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            throw new IllegalArgumentException("Timezone is required.");
        }
        try {
            ZoneId.of(timezone.trim());
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(
                    "Unknown timezone: " + timezone, exception);
        }
    }
}
