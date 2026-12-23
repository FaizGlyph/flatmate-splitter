package com.flatmate.financial.service;

import com.flatmate.financial.domain.balance.HouseholdBalances;
import com.flatmate.financial.domain.balance.MemberBalance;
import com.flatmate.financial.domain.expense.Allocation;
import com.flatmate.financial.domain.expense.Expense;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.PayerContribution;
import com.flatmate.financial.domain.money.CurrencyPolicy;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;
import com.flatmate.financial.validation.ExpenseValidator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class BalanceCalculator {

    public HouseholdBalances calculate(CurrencyPolicy policy, Set<MemberId> knownMembers,
                                       List<Expense> expenses) {
        if (policy == null) {
            throw new FinancialValidationException("Currency policy must not be null.");
        }
        if (knownMembers == null || knownMembers.isEmpty()) {
            throw new FinancialValidationException(
                    "Known member set must not be empty.");
        }
        if (expenses == null) {
            throw new FinancialValidationException("Expenses must not be null.");
        }

        Map<MemberId, Money> paid = new HashMap<>();
        Map<MemberId, Money> allocated = new HashMap<>();
        for (MemberId memberId : knownMembers) {
            paid.put(memberId, Money.zero(policy));
            allocated.put(memberId, Money.zero(policy));
        }

        for (Expense expense : expenses) {
            if (expense == null) {
                throw new FinancialValidationException(
                        "Expenses must not contain null values.");
            }
            ExpenseValidator.validateCurrencyPolicy(expense.total(), policy);
            List<MemberId> payerIds = expense.payers().stream()
                    .map(PayerContribution::memberId)
                    .toList();
            List<MemberId> allocationIds = expense.allocations().stream()
                    .map(Allocation::memberId)
                    .toList();
            ExpenseValidator.validateKnownMembers(knownMembers, payerIds);
            ExpenseValidator.validateKnownMembers(knownMembers, allocationIds);

            for (PayerContribution payer : expense.payers()) {
                paid.merge(payer.memberId(), payer.amount(), Money::add);
            }
            for (Allocation allocation : expense.allocations()) {
                allocated.merge(allocation.memberId(), allocation.amount(), Money::add);
            }
        }

        List<MemberBalance> balances = new ArrayList<>();
        List<MemberId> sortedMembers = knownMembers.stream()
                .sorted()
                .toList();
        for (MemberId memberId : sortedMembers) {
            Money paidAmount = paid.get(memberId);
            Money allocatedAmount = allocated.get(memberId);
            Money net = paidAmount.subtract(allocatedAmount);
            Money amountOwed = net.isNegative() ? net.abs() : Money.zero(policy);
            Money amountOwedTo = net.isPositive() ? net : Money.zero(policy);
            balances.add(new MemberBalance(memberId, paidAmount, allocatedAmount,
                    net, amountOwed, amountOwedTo));
        }
        return new HouseholdBalances(balances);
    }
}
