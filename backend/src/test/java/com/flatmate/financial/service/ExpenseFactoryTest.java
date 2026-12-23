package com.flatmate.financial.service;

import com.flatmate.financial.domain.expense.Allocation;
import com.flatmate.financial.domain.expense.Expense;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.PayerContribution;
import com.flatmate.financial.domain.expense.SplitMethod;
import com.flatmate.financial.exception.FinancialValidationException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.flatmate.financial.FinancialTestSupport.allocation;
import static com.flatmate.financial.FinancialTestSupport.inr;
import static com.flatmate.financial.FinancialTestSupport.member;
import static com.flatmate.financial.FinancialTestSupport.members;
import static com.flatmate.financial.FinancialTestSupport.payer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExpenseFactoryTest {

    private final ExpenseFactory factory = new ExpenseFactory();

    @Test
    void createsExpenseWithMultiplePayers() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");

        Expense expense = factory.create(inr("1000"),
                List.of(payer(a, "600"), payer(b, "400")),
                List.of(allocation(a, "333.34"), allocation(b, "333.33"),
                        allocation(c, "333.33")),
                SplitMethod.EQUAL,
                members(a, b, c));

        assertThat(expense.total()).isEqualTo(inr("1000"));
        assertThat(expense.payers()).hasSize(2);
    }

    @Test
    void rejectsPayerTotalNotMatchingExpense() {
        MemberId a = member("A");
        MemberId b = member("B");

        assertThatThrownBy(() -> factory.create(inr("100"),
                List.of(payer(a, "60"), payer(b, "30")),
                List.of(allocation(a, "50"), allocation(b, "50")),
                SplitMethod.EXACT, members(a, b)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Payer contributions");
    }

    @Test
    void rejectsDuplicatePayer() {
        MemberId a = member("A");
        MemberId b = member("B");

        assertThatThrownBy(() -> factory.create(inr("100"),
                List.of(payer(a, "50"), payer(a, "50")),
                List.of(allocation(a, "50"), allocation(b, "50")),
                SplitMethod.EXACT, members(a, b)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Duplicate payer");
    }

    @Test
    void rejectsAllocationTotalNotMatchingExpense() {
        MemberId a = member("A");
        MemberId b = member("B");

        assertThatThrownBy(() -> factory.create(inr("100"),
                List.of(payer(a, "100")),
                List.of(allocation(a, "60"), allocation(b, "30")),
                SplitMethod.EXACT, members(a, b)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Allocations");
    }

    @Test
    void rejectsDuplicateAllocation() {
        MemberId a = member("A");

        assertThatThrownBy(() -> factory.create(inr("100"),
                List.of(payer(a, "100")),
                List.of(allocation(a, "50"), allocation(a, "50")),
                SplitMethod.EXACT, members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Duplicate allocation");
    }

    @Test
    void rejectsUnknownPayer() {
        MemberId a = member("A");
        MemberId unknown = member("UNKNOWN");

        assertThatThrownBy(() -> factory.create(inr("100"),
                List.of(payer(unknown, "100")),
                List.of(allocation(a, "100")),
                SplitMethod.EXACT, members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Unknown");
    }

    @Test
    void rejectsUnknownAllocation() {
        MemberId a = member("A");
        MemberId unknown = member("UNKNOWN");

        assertThatThrownBy(() -> factory.create(inr("100"),
                List.of(payer(a, "100")),
                List.of(allocation(unknown, "100")),
                SplitMethod.EXACT, members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Unknown");
    }

    @Test
    void rejectsZeroExpense() {
        MemberId a = member("A");

        assertThatThrownBy(() -> factory.create(inr("0"),
                List.of(payer(a, "0")),
                List.of(allocation(a, "0")),
                SplitMethod.EXACT, members(a)))
                .isInstanceOf(FinancialValidationException.class);
    }

    @Test
    void rejectsNegativeExpense() {
        MemberId a = member("A");

        assertThatThrownBy(() -> factory.create(inr("-10"),
                List.of(payer(a, "10")),
                List.of(allocation(a, "10")),
                SplitMethod.EXACT, members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void rejectsNegativePayerContribution() {
        MemberId a = member("A");

        assertThatThrownBy(() -> new PayerContribution(a, inr("-1")))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("greater than zero");
    }
}
