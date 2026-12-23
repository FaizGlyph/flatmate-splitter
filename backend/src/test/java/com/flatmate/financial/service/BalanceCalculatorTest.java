package com.flatmate.financial.service;

import com.flatmate.financial.domain.balance.HouseholdBalances;
import com.flatmate.financial.domain.balance.MemberBalance;
import com.flatmate.financial.domain.expense.Expense;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.SplitMethod;
import com.flatmate.financial.exception.FinancialValidationException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.flatmate.financial.FinancialTestSupport.INR;
import static com.flatmate.financial.FinancialTestSupport.allocation;
import static com.flatmate.financial.FinancialTestSupport.inr;
import static com.flatmate.financial.FinancialTestSupport.member;
import static com.flatmate.financial.FinancialTestSupport.members;
import static com.flatmate.financial.FinancialTestSupport.payer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BalanceCalculatorTest {

    private final ExpenseFactory expenseFactory = new ExpenseFactory();
    private final BalanceCalculator calculator = new BalanceCalculator();

    @Test
    void calculatesOnePersonPayingForEveryone() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        Expense expense = expense(inr("100"),
                List.of(payer(a, "100")),
                List.of(allocation(a, "33.34"), allocation(b, "33.33"),
                        allocation(c, "33.33")),
                SplitMethod.EQUAL,
                members(a, b, c));

        HouseholdBalances balances = calculator.calculate(INR, members(a, b, c),
                List.of(expense));

        assertThat(balances.find(a).net()).isEqualTo(inr("66.66"));
        assertThat(balances.find(b).net()).isEqualTo(inr("-33.33"));
        assertThat(balances.find(c).net()).isEqualTo(inr("-33.33"));
        assertThat(balances.netSum()).isEqualTo(inr("0"));
    }

    @Test
    void calculatesMultiplePayers() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        Expense expense = expense(inr("1000"),
                List.of(payer(a, "600"), payer(b, "400")),
                List.of(allocation(a, "333.34"), allocation(b, "333.33"),
                        allocation(c, "333.33")),
                SplitMethod.EQUAL,
                members(a, b, c));

        HouseholdBalances balances = calculator.calculate(INR, members(a, b, c),
                List.of(expense));

        assertThat(balances.find(a).net()).isEqualTo(inr("266.66"));
        assertThat(balances.find(b).net()).isEqualTo(inr("66.67"));
        assertThat(balances.find(c).net()).isEqualTo(inr("-333.33"));
    }

    @Test
    void calculatesSeveralExpenses() {
        MemberId a = member("A");
        MemberId b = member("B");
        Expense first = expense(inr("100"),
                List.of(payer(a, "100")),
                List.of(allocation(a, "50"), allocation(b, "50")),
                SplitMethod.EXACT, members(a, b));
        Expense second = expense(inr("80"),
                List.of(payer(b, "80")),
                List.of(allocation(a, "40"), allocation(b, "40")),
                SplitMethod.EXACT, members(a, b));

        HouseholdBalances balances = calculator.calculate(INR, members(a, b),
                List.of(first, second));

        assertThat(balances.find(a).paid()).isEqualTo(inr("100"));
        assertThat(balances.find(a).allocated()).isEqualTo(inr("90"));
        assertThat(balances.find(a).net()).isEqualTo(inr("10"));
        assertThat(balances.find(b).net()).isEqualTo(inr("-10"));
    }

    @Test
    void handlesMembersWithNoExpenses() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");

        HouseholdBalances balances = calculator.calculate(INR, members(a, b, c),
                List.of());

        assertThat(balances.find(a).net()).isEqualTo(inr("0"));
        assertThat(balances.find(b).net()).isEqualTo(inr("0"));
        assertThat(balances.find(c).net()).isEqualTo(inr("0"));
        assertThat(balances.netSum()).isEqualTo(inr("0"));
    }

    @Test
    void identifiesMembersWhoOweNothing() {
        MemberId a = member("A");
        MemberId b = member("B");
        Expense expense = expense(inr("100"),
                List.of(payer(a, "100")),
                List.of(allocation(a, "50"), allocation(b, "50")),
                SplitMethod.EXACT, members(a, b));

        HouseholdBalances balances = calculator.calculate(INR, members(a, b),
                List.of(expense));

        assertThat(balances.find(a).amountOwed()).isEqualTo(inr("0"));
        assertThat(balances.find(a).amountOwedTo()).isEqualTo(inr("50"));
        assertThat(balances.find(b).amountOwed()).isEqualTo(inr("50"));
        assertThat(balances.find(b).amountOwedTo()).isEqualTo(inr("0"));
    }

    @Test
    void ensuresNetBalancesSumToZero() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        Expense first = expense(inr("100"),
                List.of(payer(a, "100")),
                List.of(allocation(a, "40"), allocation(b, "30"),
                        allocation(c, "30")),
                SplitMethod.EXACT, members(a, b, c));
        Expense second = expense(inr("50"),
                List.of(payer(b, "50")),
                List.of(allocation(a, "10"), allocation(b, "20"),
                        allocation(c, "20")),
                SplitMethod.EXACT, members(a, b, c));

        HouseholdBalances balances = calculator.calculate(INR, members(a, b, c),
                List.of(first, second));

        assertThat(balances.netSum()).isEqualTo(inr("0"));
    }

    @Test
    void rejectsUnknownExpenseMember() {
        MemberId a = member("A");
        MemberId unknown = member("UNKNOWN");
        Expense expense = expense(inr("10"),
                List.of(payer(a, "10")),
                List.of(allocation(unknown, "10")),
                SplitMethod.EXACT, members(a, unknown));

        assertThatThrownBy(() -> calculator.calculate(INR, members(a),
                List.of(expense)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Unknown");
    }

    private Expense expense(com.flatmate.financial.domain.money.Money total,
                            List<com.flatmate.financial.domain.expense.PayerContribution> payers,
                            List<com.flatmate.financial.domain.expense.Allocation> allocations,
                            SplitMethod method, java.util.Set<MemberId> known) {
        return expenseFactory.create(total, payers, allocations, method, known);
    }
}
