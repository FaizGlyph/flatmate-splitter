package com.flatmate.financial.service;

import com.flatmate.financial.domain.balance.HouseholdBalances;
import com.flatmate.financial.domain.balance.MemberBalance;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.domain.settlement.SettlementSuggestion;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.flatmate.financial.FinancialTestSupport.INR;
import static com.flatmate.financial.FinancialTestSupport.inr;
import static com.flatmate.financial.FinancialTestSupport.member;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettlementEngineTest {

    private final SettlementEngine engine = new SettlementEngine();

    @Test
    void suggestsTwoMemberSettlement() {
        MemberId a = member("A");
        MemberId b = member("B");
        HouseholdBalances balances = balances(
                balance(a, "50", "0"),
                balance(b, "0", "50"));

        List<SettlementSuggestion> suggestions = engine.suggest(balances);

        assertThat(suggestions).containsExactly(
                new SettlementSuggestion(b, a, inr("50")));
    }

    @Test
    void handlesMultipleDebtorsAndCreditors() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        MemberId d = member("D");
        HouseholdBalances balances = balances(
                balance(a, "100", "0"),
                balance(b, "50", "0"),
                balance(c, "0", "80"),
                balance(d, "0", "70"));

        List<SettlementSuggestion> suggestions = engine.suggest(balances);

        assertThat(suggestions).hasSize(3);
        assertThat(suggestions.stream().map(SettlementSuggestion::amount)
                .reduce(Money.zero(INR), Money::add))
                .isEqualTo(inr("150"));
    }

    @Test
    void returnsNoSuggestionsForAlreadyBalancedHousehold() {
        MemberId a = member("A");
        MemberId b = member("B");
        HouseholdBalances balances = balances(
                balance(a, "0", "0"),
                balance(b, "0", "0"));

        assertThat(engine.suggest(balances)).isEmpty();
    }

    @Test
    void makesTieBreakingDeterministic() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        MemberId d = member("D");
        HouseholdBalances balances = balances(
                balance(a, "50", "0"),
                balance(b, "50", "0"),
                balance(c, "0", "50"),
                balance(d, "0", "50"));

        List<SettlementSuggestion> suggestions = engine.suggest(balances);

        assertThat(suggestions).containsExactly(
                new SettlementSuggestion(c, a, inr("50")),
                new SettlementSuggestion(d, b, inr("50")));
    }

    @Test
    void reconcilesAllOutstandingBalances() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        MemberId d = member("D");
        HouseholdBalances balances = balances(
                balance(a, "70", "0"),
                balance(b, "30", "0"),
                balance(c, "0", "40"),
                balance(d, "0", "60"));

        List<SettlementSuggestion> suggestions = engine.suggest(balances);

        Money creditorSum = suggestions.stream()
                .map(SettlementSuggestion::amount)
                .reduce(Money.zero(INR), Money::add);
        assertThat(creditorSum).isEqualTo(inr("100"));
        assertThat(suggestions).hasSize(3);
    }

    @Test
    void supportsMultipleValidSettlementSuggestions() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        HouseholdBalances balances = balances(
                balance(a, "60", "0"),
                balance(b, "0", "25"),
                balance(c, "0", "35"));

        List<SettlementSuggestion> suggestions = engine.suggest(balances);

        assertThat(suggestions).hasSize(2);
        assertThat(suggestions.stream()
                .map(SettlementSuggestion::amount)
                .reduce(Money.zero(INR), Money::add))
                .isEqualTo(inr("60"));
    }

    @Test
    void applyingSuggestionsReconcilesFinalBalancesToZero() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        MemberId d = member("D");
        HouseholdBalances balances = balances(
                balance(a, "70", "0"),
                balance(b, "30", "0"),
                balance(c, "0", "40"),
                balance(d, "0", "60"));
        Map<MemberId, Money> finalBalances = new HashMap<>();
        finalBalances.put(a, inr("70"));
        finalBalances.put(b, inr("30"));
        finalBalances.put(c, inr("-40"));
        finalBalances.put(d, inr("-60"));

        for (SettlementSuggestion suggestion : engine.suggest(balances)) {
            finalBalances.merge(suggestion.from(), suggestion.amount(), Money::add);
            finalBalances.merge(suggestion.to(), suggestion.amount(), Money::subtract);
        }

        assertThat(finalBalances.values())
                .allSatisfy(balance -> assertThat(balance).isEqualTo(inr("0")));
    }

    @Test
    void rejectsNullMemberBalance() {
        MemberBalance valid = balance(member("A"), "0", "0");

        assertThatThrownBy(() -> new HouseholdBalances(Arrays.asList(valid, null)))
                .isInstanceOf(com.flatmate.financial.exception.FinancialValidationException.class)
                .hasMessageContaining("null");
    }

    private HouseholdBalances balances(MemberBalance... balances) {
        return new HouseholdBalances(List.of(balances));
    }

    private MemberBalance balance(MemberId memberId, String paid, String allocated) {
        Money paidMoney = inr(paid);
        Money allocatedMoney = inr(allocated);
        Money net = paidMoney.subtract(allocatedMoney);
        Money owed = net.isNegative() ? net.abs() : inr("0");
        Money owedTo = net.isPositive() ? net : inr("0");
        return new MemberBalance(memberId, paidMoney, allocatedMoney,
                net, owed, owedTo);
    }
}
