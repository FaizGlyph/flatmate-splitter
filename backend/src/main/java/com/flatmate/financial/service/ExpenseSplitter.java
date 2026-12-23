package com.flatmate.financial.service;

import com.flatmate.financial.domain.expense.Allocation;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.PercentageAllocation;
import com.flatmate.financial.domain.expense.ShareAllocation;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;
import com.flatmate.financial.validation.ExpenseValidator;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Component
public final class ExpenseSplitter {

    public List<Allocation> equal(Money total, List<MemberId> memberIds,
                                  Set<MemberId> knownMembers) {
        ExpenseValidator.validatePositiveMoney(total);
        ExpenseValidator.validateMemberList(memberIds, knownMembers);
        List<BigDecimal> weights = new ArrayList<>();
        for (int index = 0; index < memberIds.size(); index++) {
            weights.add(BigDecimal.ONE);
        }
        return allocate(total, memberIds, weights);
    }

    public List<Allocation> exact(Money total, List<Allocation> allocations,
                                  Set<MemberId> knownMembers) {
        ExpenseValidator.validatePositiveMoney(total);
        ExpenseValidator.validateAllocations(total, allocations);
        List<MemberId> memberIds = allocations.stream()
                .map(Allocation::memberId)
                .toList();
        ExpenseValidator.validateKnownMembers(knownMembers, memberIds);
        return List.copyOf(allocations);
    }

    public List<Allocation> percentage(Money total,
                                       List<PercentageAllocation> allocations,
                                       Set<MemberId> knownMembers) {
        ExpenseValidator.validatePositiveMoney(total);
        ExpenseValidator.validatePercentageAllocations(allocations, knownMembers);
        List<MemberId> memberIds = allocations.stream()
                .map(PercentageAllocation::memberId)
                .toList();
        List<BigDecimal> weights = allocations.stream()
                .map(allocation -> allocation.percentage().value())
                .toList();
        return allocate(total, memberIds, weights);
    }

    public List<Allocation> shares(Money total, List<ShareAllocation> allocations,
                                   Set<MemberId> knownMembers) {
        ExpenseValidator.validatePositiveMoney(total);
        ExpenseValidator.validateShareAllocations(allocations, knownMembers);
        List<MemberId> memberIds = allocations.stream()
                .map(ShareAllocation::memberId)
                .toList();
        List<BigDecimal> weights = allocations.stream()
                .map(allocation -> allocation.weight().value())
                .toList();
        return allocate(total, memberIds, weights);
    }

    private List<Allocation> allocate(Money total, List<MemberId> memberIds,
                                      List<BigDecimal> weights) {
        BigInteger totalMinorUnits = total.minorUnits();
        BigDecimal totalWeight = weights.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigInteger[] baseUnits = new BigInteger[weights.size()];
        List<Remainder> remainders = new ArrayList<>();
        BigInteger allocated = BigInteger.ZERO;

        for (int index = 0; index < weights.size(); index++) {
            BigDecimal numerator = new BigDecimal(totalMinorUnits)
                    .multiply(weights.get(index));
            BigDecimal[] quotientAndRemainder =
                    numerator.divideAndRemainder(totalWeight);
            BigInteger base = quotientAndRemainder[0].toBigIntegerExact();
            baseUnits[index] = base;
            allocated = allocated.add(base);
            remainders.add(new Remainder(index, quotientAndRemainder[1]));
        }

        BigInteger remaining = totalMinorUnits.subtract(allocated);
        if (remaining.signum() < 0 || remaining.compareTo(BigInteger.valueOf(weights.size())) > 0) {
            throw new FinancialValidationException(
                    "Unable to reconcile split remainder.");
        }

        remainders.sort(Comparator
                .comparing(Remainder::fractionalRemainder)
                .reversed()
                .thenComparing(Remainder::index));
        for (int index = 0; index < remaining.intValueExact(); index++) {
            int target = remainders.get(index).index();
            baseUnits[target] = baseUnits[target].add(BigInteger.ONE);
        }

        List<Allocation> allocations = new ArrayList<>();
        for (int index = 0; index < memberIds.size(); index++) {
            Money amount = Money.fromMinorUnits(total.policy(), baseUnits[index]);
            allocations.add(new Allocation(memberIds.get(index), amount));
        }
        return List.copyOf(allocations);
    }

    private record Remainder(int index, BigDecimal fractionalRemainder) {
    }
}
