package com.flatmate.financial.service;

import com.flatmate.financial.domain.balance.HouseholdBalances;
import com.flatmate.financial.domain.balance.MemberBalance;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.domain.settlement.SettlementSuggestion;
import com.flatmate.financial.exception.FinancialValidationException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class SettlementEngine {

    public List<SettlementSuggestion> suggest(HouseholdBalances balances) {
        if (balances == null) {
            throw new FinancialValidationException("Household balances must not be null.");
        }

        List<MemberBalance> creditors = balances.balances().stream()
                .filter(balance -> balance.net().isPositive())
                .sorted(Comparator
                        .comparing(MemberBalance::net)
                        .reversed()
                        .thenComparing(MemberBalance::memberId))
                .toList();
        List<MemberBalance> debtors = balances.balances().stream()
                .filter(balance -> balance.net().isNegative())
                .sorted(Comparator
                        .comparing(MemberBalance::net)
                        .thenComparing(MemberBalance::memberId))
                .toList();

        List<SettlementSuggestion> suggestions = new ArrayList<>();
        int creditorIndex = 0;
        int debtorIndex = 0;
        Money creditorRemaining = creditors.isEmpty()
                ? Money.zero(balances.balances().get(0).net().policy())
                : creditors.get(0).net();
        Money debtorRemaining = debtors.isEmpty()
                ? Money.zero(balances.balances().get(0).net().policy())
                : debtors.get(0).net().abs();

        while (creditorIndex < creditors.size() && debtorIndex < debtors.size()) {
            Money amount = creditorRemaining.compareTo(debtorRemaining) <= 0
                    ? creditorRemaining
                    : debtorRemaining;
            suggestions.add(new SettlementSuggestion(
                    debtors.get(debtorIndex).memberId(),
                    creditors.get(creditorIndex).memberId(),
                    amount));

            creditorRemaining = creditorRemaining.subtract(amount);
            debtorRemaining = debtorRemaining.subtract(amount);

            if (creditorRemaining.isZero()) {
                creditorIndex++;
                if (creditorIndex < creditors.size()) {
                    creditorRemaining = creditors.get(creditorIndex).net();
                }
            }
            if (debtorRemaining.isZero()) {
                debtorIndex++;
                if (debtorIndex < debtors.size()) {
                    debtorRemaining = debtors.get(debtorIndex).net().abs();
                }
            }
        }

        if (creditorIndex < creditors.size() || debtorIndex < debtors.size()) {
            throw new FinancialValidationException(
                    "Settlement suggestions could not reconcile household balances.");
        }
        return List.copyOf(suggestions);
    }
}
