package com.flatmate.financial.domain.balance;

import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class HouseholdBalances {

    private final List<MemberBalance> balances;
    private final Map<MemberId, MemberBalance> balancesByMember;

    public HouseholdBalances(List<MemberBalance> balances) {
        Objects.requireNonNull(balances, "balances must not be null");
        if (balances.isEmpty()) {
            throw new FinancialValidationException(
                    "Household balances must contain at least one member.");
        }
        if (balances.stream().anyMatch(Objects::isNull)) {
            throw new FinancialValidationException(
                    "Household balances must not contain null values.");
        }

        List<MemberBalance> sorted = new ArrayList<>(balances);
        sorted.sort(Comparator.comparing(MemberBalance::memberId));
        Map<MemberId, MemberBalance> indexed = new HashMap<>();
        Money sum = Money.zero(sorted.get(0).net().policy());
        for (MemberBalance balance : sorted) {
            if (indexed.put(balance.memberId(), balance) != null) {
                throw new FinancialValidationException(
                        "Duplicate member balance: " + balance.memberId() + ".");
            }
            if (!balance.net().policy().equals(sum.policy())) {
                throw new FinancialValidationException(
                        "All member balances must use the same currency policy.");
            }
            sum = sum.add(balance.net());
        }
        if (!sum.isZero()) {
            throw new FinancialValidationException(
                    "Household net balances must sum to zero.");
        }
        this.balances = List.copyOf(sorted);
        this.balancesByMember = Map.copyOf(indexed);
    }

    public List<MemberBalance> balances() {
        return balances;
    }

    public MemberBalance find(MemberId memberId) {
        MemberBalance balance = balancesByMember.get(memberId);
        if (balance == null) {
            throw new FinancialValidationException(
                    "No balance exists for member: " + memberId + ".");
        }
        return balance;
    }

    public Money netSum() {
        Money sum = Money.zero(balances.get(0).net().policy());
        for (MemberBalance balance : balances) {
            sum = sum.add(balance.net());
        }
        return sum;
    }
}
