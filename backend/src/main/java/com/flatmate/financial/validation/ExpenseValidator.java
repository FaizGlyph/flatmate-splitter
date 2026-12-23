package com.flatmate.financial.validation;

import com.flatmate.financial.domain.expense.Allocation;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.PayerContribution;
import com.flatmate.financial.domain.expense.PercentageAllocation;
import com.flatmate.financial.domain.expense.ShareAllocation;
import com.flatmate.financial.domain.expense.SplitMethod;
import com.flatmate.financial.domain.money.CurrencyPolicy;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ExpenseValidator {

    private ExpenseValidator() {
    }

    public static void validateExpense(Money total, List<PayerContribution> payers,
                                       List<Allocation> allocations,
                                       SplitMethod splitMethod) {
        validatePositiveMoney(total);
        validatePayers(total, payers);
        validateAllocations(total, allocations);
        if (splitMethod == null) {
            throw new FinancialValidationException("Split method must not be null.");
        }
    }

    public static void validatePositiveMoney(Money money) {
        if (money == null) {
            throw new FinancialValidationException("Money value must not be null.");
        }
        if (!money.isPositive()) {
            throw new FinancialValidationException(
                    "Expense amount must be greater than zero.");
        }
    }

    public static void validatePayers(Money total, List<PayerContribution> payers) {
        if (payers == null || payers.isEmpty()) {
            throw new FinancialValidationException(
                    "At least one payer contribution is required.");
        }
        Set<MemberId> seen = new HashSet<>();
        Money sum = Money.zero(total.policy());
        for (PayerContribution payer : payers) {
            if (payer == null) {
                throw new FinancialValidationException(
                        "Payer contributions must not contain null values.");
            }
            if (!seen.add(payer.memberId())) {
                throw new FinancialValidationException(
                        "Duplicate payer member: " + payer.memberId() + ".");
            }
            if (!payer.amount().policy().equals(total.policy())) {
                throw new FinancialValidationException(
                        "Payer contribution currency does not match expense currency.");
            }
            sum = sum.add(payer.amount());
        }
        if (!sum.equals(total)) {
            throw new FinancialValidationException(
                    "Payer contributions (" + sum + ") do not equal expense total (" + total + ").");
        }
    }

    public static void validateAllocations(Money total, List<Allocation> allocations) {
        if (allocations == null || allocations.isEmpty()) {
            throw new FinancialValidationException(
                    "At least one allocation is required.");
        }
        Set<MemberId> seen = new HashSet<>();
        Money sum = Money.zero(total.policy());
        for (Allocation allocation : allocations) {
            if (allocation == null) {
                throw new FinancialValidationException(
                        "Allocations must not contain null values.");
            }
            if (!seen.add(allocation.memberId())) {
                throw new FinancialValidationException(
                        "Duplicate allocation member: " + allocation.memberId() + ".");
            }
            if (!allocation.amount().policy().equals(total.policy())) {
                throw new FinancialValidationException(
                        "Allocation currency does not match expense currency.");
            }
            sum = sum.add(allocation.amount());
        }
        if (!sum.equals(total)) {
            throw new FinancialValidationException(
                    "Allocations (" + sum + ") do not equal expense total (" + total + ").");
        }
    }

    public static void validateKnownMembers(Set<MemberId> knownMembers,
                                            Collection<MemberId> referencedMembers) {
        if (knownMembers == null || knownMembers.isEmpty()) {
            throw new FinancialValidationException(
                    "Known member set must not be empty.");
        }
        if (referencedMembers == null || referencedMembers.isEmpty()) {
            throw new FinancialValidationException(
                    "Referenced member list must not be empty.");
        }
        for (MemberId memberId : referencedMembers) {
            if (memberId == null) {
                throw new FinancialValidationException(
                        "Referenced member IDs must not contain null values.");
            }
            if (!knownMembers.contains(memberId)) {
                throw new FinancialValidationException(
                        "Unknown member reference: " + memberId + ".");
            }
        }
    }

    public static void validateMemberList(List<MemberId> memberIds,
                                          Set<MemberId> knownMembers) {
        if (memberIds == null || memberIds.isEmpty()) {
            throw new FinancialValidationException(
                    "At least one member is required.");
        }
        validateKnownMembers(knownMembers, memberIds);
        Set<MemberId> seen = new HashSet<>();
        for (MemberId memberId : memberIds) {
            if (!seen.add(memberId)) {
                throw new FinancialValidationException(
                        "Duplicate member: " + memberId + ".");
            }
        }
    }

    public static void validatePercentageAllocations(
            List<PercentageAllocation> allocations, Set<MemberId> knownMembers) {
        if (allocations == null || allocations.isEmpty()) {
            throw new FinancialValidationException(
                    "At least one percentage allocation is required.");
        }
        Set<MemberId> seen = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (PercentageAllocation allocation : allocations) {
            if (allocation == null) {
                throw new FinancialValidationException(
                        "Percentage allocations must not contain null values.");
            }
            if (!seen.add(allocation.memberId())) {
                throw new FinancialValidationException(
                        "Duplicate percentage member: " + allocation.memberId() + ".");
            }
            validateKnownMembers(knownMembers, List.of(allocation.memberId()));
            total = total.add(allocation.percentage().value());
        }
        if (total.compareTo(new BigDecimal("100")) != 0) {
            throw new FinancialValidationException(
                    "Percentages must total exactly 100.");
        }
    }

    public static void validateShareAllocations(
            List<ShareAllocation> allocations, Set<MemberId> knownMembers) {
        if (allocations == null || allocations.isEmpty()) {
            throw new FinancialValidationException(
                    "At least one share allocation is required.");
        }
        Set<MemberId> seen = new HashSet<>();
        for (ShareAllocation allocation : allocations) {
            if (allocation == null) {
                throw new FinancialValidationException(
                        "Share allocations must not contain null values.");
            }
            if (!seen.add(allocation.memberId())) {
                throw new FinancialValidationException(
                        "Duplicate share member: " + allocation.memberId() + ".");
            }
            validateKnownMembers(knownMembers, List.of(allocation.memberId()));
        }
    }

    public static void validateCurrencyPolicy(Money money, CurrencyPolicy policy) {
        if (money == null || policy == null) {
            throw new FinancialValidationException(
                    "Money and currency policy must not be null.");
        }
        if (!money.policy().equals(policy)) {
            throw new FinancialValidationException(
                    "Money currency policy does not match the household policy.");
        }
    }
}
