package com.flatmate.financial.service;

import com.flatmate.financial.application.RecordSettlementCommand;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.money.CurrencyPolicy;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.domain.settlement.SettlementRecord;
import com.flatmate.financial.exception.FinancialValidationException;
import com.flatmate.financial.persistence.SettlementEntity;
import com.flatmate.financial.persistence.SettlementRepository;
import com.flatmate.household.persistence.HouseholdEntity;
import com.flatmate.household.persistence.HouseholdMembershipEntity;
import com.flatmate.household.persistence.HouseholdMembershipRepository;
import com.flatmate.household.persistence.HouseholdRepository;
import com.flatmate.household.persistence.MembershipStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class SettlementPersistenceService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMembershipRepository membershipRepository;
    private final SettlementRepository settlementRepository;
    private final CurrencyPolicyResolver policyResolver;
    private final SettlementRecorder recorder;

    public SettlementPersistenceService(
            HouseholdRepository householdRepository,
            HouseholdMembershipRepository membershipRepository,
            SettlementRepository settlementRepository,
            CurrencyPolicyResolver policyResolver,
            SettlementRecorder recorder) {
        this.householdRepository = householdRepository;
        this.membershipRepository = membershipRepository;
        this.settlementRepository = settlementRepository;
        this.policyResolver = policyResolver;
        this.recorder = recorder;
    }

    @Transactional
    public SettlementEntity recordSettlement(RecordSettlementCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        validateCommand(command);
        HouseholdEntity household = householdRepository.findById(command.householdId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Household not found: " + command.householdId()));
        HouseholdMembershipEntity payer =
                membershipRepository.findById(command.payerMembershipId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Payer membership not found: "
                                        + command.payerMembershipId()));
        HouseholdMembershipEntity recipient =
                membershipRepository.findById(command.recipientMembershipId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Recipient membership not found: "
                                        + command.recipientMembershipId()));
        validateMembership(household, payer);
        validateMembership(household, recipient);

        CurrencyPolicy policy = policyResolver.resolve(command.currency());
        Money amount = Money.of(policy, command.amount());
        SettlementRecord record = recorder.record(
                new MemberId(payer.getId().toString()),
                new MemberId(recipient.getId().toString()),
                amount,
                Set.of(new MemberId(payer.getId().toString()),
                        new MemberId(recipient.getId().toString())));

        SettlementEntity entity = new SettlementEntity(
                household, payer, recipient, record.amount().amount(),
                command.currency().trim().toUpperCase(),
                command.description());
        return settlementRepository.save(entity);
    }

    @Transactional(readOnly = true)
    public Page<SettlementEntity> getHouseholdSettlements(
            UUID householdId, Pageable pageable) {
        if (!householdRepository.existsById(householdId)) {
            throw new IllegalArgumentException(
                    "Household not found: " + householdId);
        }
        return settlementRepository.findByHouseholdId(householdId, pageable);
    }

    private void validateCommand(RecordSettlementCommand command) {
        if (command.householdId() == null
                || command.payerMembershipId() == null
                || command.recipientMembershipId() == null
                || command.amount() == null
                || command.currency() == null) {
            throw new FinancialValidationException(
                    "Settlement command contains missing required values.");
        }
        if (command.payerMembershipId().equals(command.recipientMembershipId())) {
            throw new FinancialValidationException(
                    "Settlement payer and recipient must be different.");
        }
        if (command.description() != null
                && command.description().trim().length() > 1000) {
            throw new FinancialValidationException(
                    "Settlement description exceeds 1000 characters.");
        }
    }

    private void validateMembership(HouseholdEntity household,
                                    HouseholdMembershipEntity membership) {
        if (!membership.getHousehold().getId().equals(household.getId())
                || membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new FinancialValidationException(
                    "Settlement membership is not active in the household.");
        }
    }
}
