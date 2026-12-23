package com.flatmate.expense.service;

import com.flatmate.expense.application.AllocationInput;
import com.flatmate.expense.application.CreateExpenseCommand;
import com.flatmate.expense.application.PayerInput;
import com.flatmate.expense.persistence.ExpenseAllocationRepository;
import com.flatmate.expense.persistence.ExpenseEntity;
import com.flatmate.expense.persistence.ExpensePayerRepository;
import com.flatmate.expense.persistence.ExpenseRepository;
import com.flatmate.financial.domain.expense.Allocation;
import com.flatmate.financial.domain.expense.Expense;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.PayerContribution;
import com.flatmate.financial.domain.expense.Percentage;
import com.flatmate.financial.domain.expense.PercentageAllocation;
import com.flatmate.financial.domain.expense.ShareAllocation;
import com.flatmate.financial.domain.expense.ShareWeight;
import com.flatmate.financial.domain.expense.SplitMethod;
import com.flatmate.financial.domain.money.CurrencyPolicy;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;
import com.flatmate.financial.service.CurrencyPolicyResolver;
import com.flatmate.financial.service.ExpenseFactory;
import com.flatmate.financial.service.ExpenseSplitter;
import com.flatmate.household.persistence.HouseholdEntity;
import com.flatmate.household.persistence.HouseholdMembershipEntity;
import com.flatmate.household.persistence.HouseholdMembershipRepository;
import com.flatmate.household.persistence.HouseholdRepository;
import com.flatmate.household.persistence.MembershipStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class ExpensePersistenceService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMembershipRepository membershipRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpensePayerRepository payerRepository;
    private final ExpenseAllocationRepository allocationRepository;
    private final CurrencyPolicyResolver policyResolver;
    private final ExpenseSplitter splitter;
    private final ExpenseFactory expenseFactory;

    public ExpensePersistenceService(HouseholdRepository householdRepository,
                                     HouseholdMembershipRepository membershipRepository,
                                     ExpenseRepository expenseRepository,
                                     ExpensePayerRepository payerRepository,
                                     ExpenseAllocationRepository allocationRepository,
                                     CurrencyPolicyResolver policyResolver,
                                     ExpenseSplitter splitter,
                                     ExpenseFactory expenseFactory) {
        this.householdRepository = householdRepository;
        this.membershipRepository = membershipRepository;
        this.expenseRepository = expenseRepository;
        this.payerRepository = payerRepository;
        this.allocationRepository = allocationRepository;
        this.policyResolver = policyResolver;
        this.splitter = splitter;
        this.expenseFactory = expenseFactory;
    }

    @Transactional
    public ExpenseEntity createExpense(CreateExpenseCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        validateCommand(command);

        HouseholdEntity household = householdRepository.findById(command.householdId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Household not found: " + command.householdId()));
        CurrencyPolicy policy = policyResolver.resolve(command.currency());
        Money total = Money.of(policy, command.amount());

        Set<UUID> referencedIds = collectReferencedIds(command);
        Map<UUID, HouseholdMembershipEntity> memberships =
                loadMemberships(command.householdId(), referencedIds);
        HouseholdMembershipEntity creator =
                requireMembership(memberships, command.createdByMembershipId());

        List<PayerContribution> payerContributions =
                buildPayerContributions(command.payers(), memberships, policy);
        List<Allocation> allocations = buildAllocations(
                command.splitMethod(), total, command.allocations(),
                memberships, policy);

        Set<MemberId> knownMembers = memberships.keySet().stream()
                .map(UUID::toString)
                .map(MemberId::new)
                .collect(java.util.stream.Collectors.toSet());
        Expense domainExpense = expenseFactory.create(
                total, payerContributions, allocations,
                command.splitMethod(), knownMembers);

        ExpenseEntity entity = new ExpenseEntity(
                household, command.description().trim(), domainExpense.total().amount(),
                command.currency().trim().toUpperCase(), command.category(),
                command.expenseDate(), creator);
        for (PayerContribution payer : domainExpense.payers()) {
            UUID membershipId = UUID.fromString(payer.memberId().value());
            entity.addPayer(memberships.get(membershipId), payer.amount().amount());
        }
        for (Allocation allocation : domainExpense.allocations()) {
            UUID membershipId = UUID.fromString(allocation.memberId().value());
            entity.addAllocation(memberships.get(membershipId),
                    allocation.amount().amount(), command.splitMethod());
        }

        ExpenseEntity saved = expenseRepository.save(entity);
        payerRepository.saveAll(saved.getPayers());
        allocationRepository.saveAll(saved.getAllocations());
        expenseRepository.flush();
        return saved;
    }

    @Transactional(readOnly = true)
    public ExpenseEntity getExpense(UUID expenseId) {
        return expenseRepository.findWithDetailsById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Expense not found: " + expenseId));
    }

    @Transactional(readOnly = true)
    public Page<ExpenseEntity> getHouseholdExpenses(UUID householdId,
                                                    Pageable pageable) {
        if (!householdRepository.existsById(householdId)) {
            throw new IllegalArgumentException(
                    "Household not found: " + householdId);
        }
        return expenseRepository.findByHouseholdId(householdId, pageable);
    }

    private void validateCommand(CreateExpenseCommand command) {
        if (command.householdId() == null
                || command.createdByMembershipId() == null
                || command.description() == null
                || command.amount() == null
                || command.currency() == null
                || command.category() == null
                || command.expenseDate() == null
                || command.splitMethod() == null
                || command.payers() == null
                || command.allocations() == null) {
            throw new FinancialValidationException(
                    "Expense command contains missing required values.");
        }
        if (command.description().isBlank()
                || command.description().trim().length() > 500) {
            throw new FinancialValidationException(
                    "Expense description must be between 1 and 500 characters.");
        }
        if (command.payers().isEmpty() || command.allocations().isEmpty()) {
            throw new FinancialValidationException(
                    "Expense requires payers and allocations.");
        }
    }

    private Set<UUID> collectReferencedIds(CreateExpenseCommand command) {
        Set<UUID> ids = new HashSet<>();
        ids.add(command.createdByMembershipId());
        command.payers().forEach(payer -> {
            if (payer == null || payer.membershipId() == null) {
                throw new FinancialValidationException(
                        "Payer membership ID must not be null.");
            }
            ids.add(payer.membershipId());
        });
        command.allocations().forEach(allocation -> {
            if (allocation == null || allocation.membershipId() == null) {
                throw new FinancialValidationException(
                        "Allocation membership ID must not be null.");
            }
            ids.add(allocation.membershipId());
        });
        return ids;
    }

    private Map<UUID, HouseholdMembershipEntity> loadMemberships(
            UUID householdId, Set<UUID> membershipIds) {
        Map<UUID, HouseholdMembershipEntity> memberships = new HashMap<>();
        for (HouseholdMembershipEntity membership :
                membershipRepository.findAllById(membershipIds)) {
            if (!membership.getHousehold().getId().equals(householdId)
                    || membership.getStatus() != MembershipStatus.ACTIVE) {
                throw new FinancialValidationException(
                        "Membership does not belong to the active household: "
                                + membership.getId());
            }
            memberships.put(membership.getId(), membership);
        }
        if (memberships.size() != membershipIds.size()) {
            throw new FinancialValidationException(
                    "One or more membership references are unknown.");
        }
        return memberships;
    }

    private HouseholdMembershipEntity requireMembership(
            Map<UUID, HouseholdMembershipEntity> memberships, UUID id) {
        HouseholdMembershipEntity membership = memberships.get(id);
        if (membership == null) {
            throw new FinancialValidationException(
                    "Unknown membership reference: " + id);
        }
        return membership;
    }

    private List<PayerContribution> buildPayerContributions(
            List<PayerInput> inputs,
            Map<UUID, HouseholdMembershipEntity> memberships,
            CurrencyPolicy policy) {
        List<PayerContribution> contributions = new ArrayList<>();
        for (PayerInput input : inputs) {
            if (input == null || input.amount() == null) {
                throw new FinancialValidationException(
                        "Payer input must contain an amount.");
            }
            requireMembership(memberships, input.membershipId());
            contributions.add(new PayerContribution(
                    new MemberId(input.membershipId().toString()),
                    Money.of(policy, input.amount())));
        }
        return contributions;
    }

    private List<Allocation> buildAllocations(
            SplitMethod splitMethod, Money total,
            List<AllocationInput> inputs,
            Map<UUID, HouseholdMembershipEntity> memberships,
            CurrencyPolicy policy) {
        List<MemberId> memberIds = inputs.stream()
                .map(input -> new MemberId(input.membershipId().toString()))
                .toList();
        Set<MemberId> knownMembers = memberships.keySet().stream()
                .map(UUID::toString)
                .map(MemberId::new)
                .collect(java.util.stream.Collectors.toSet());

        return switch (splitMethod) {
            case EQUAL -> splitter.equal(total, memberIds, knownMembers);
            case EXACT -> {
                List<Allocation> allocations = new ArrayList<>();
                for (AllocationInput input : inputs) {
                    requireMembership(memberships, input.membershipId());
                    if (input.amount() == null) {
                        throw new FinancialValidationException(
                                "Exact allocation amount is required.");
                    }
                    allocations.add(new Allocation(
                            new MemberId(input.membershipId().toString()),
                            Money.of(policy, input.amount())));
                }
                yield splitter.exact(total, allocations, knownMembers);
            }
            case PERCENTAGE -> {
                List<PercentageAllocation> percentages = new ArrayList<>();
                for (AllocationInput input : inputs) {
                    requireMembership(memberships, input.membershipId());
                    if (input.percentage() == null) {
                        throw new FinancialValidationException(
                                "Percentage allocation value is required.");
                    }
                    percentages.add(new PercentageAllocation(
                            new MemberId(input.membershipId().toString()),
                            new Percentage(input.percentage())));
                }
                yield splitter.percentage(total, percentages, knownMembers);
            }
            case SHARE -> {
                List<ShareAllocation> shares = new ArrayList<>();
                for (AllocationInput input : inputs) {
                    requireMembership(memberships, input.membershipId());
                    if (input.shareWeight() == null) {
                        throw new FinancialValidationException(
                                "Share weight is required.");
                    }
                    shares.add(new ShareAllocation(
                            new MemberId(input.membershipId().toString()),
                            new ShareWeight(input.shareWeight())));
                }
                yield splitter.shares(total, shares, knownMembers);
            }
        };
    }
}
