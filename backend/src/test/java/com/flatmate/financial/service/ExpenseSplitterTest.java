package com.flatmate.financial.service;

import com.flatmate.financial.domain.expense.Allocation;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.Percentage;
import com.flatmate.financial.domain.expense.PercentageAllocation;
import com.flatmate.financial.domain.expense.ShareAllocation;
import com.flatmate.financial.domain.expense.ShareWeight;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static com.flatmate.financial.FinancialTestSupport.allocation;
import static com.flatmate.financial.FinancialTestSupport.inr;
import static com.flatmate.financial.FinancialTestSupport.member;
import static com.flatmate.financial.FinancialTestSupport.members;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExpenseSplitterTest {

    private final ExpenseSplitter splitter = new ExpenseSplitter();

    @Test
    void splitsOneThousandEquallyBetweenFourMembers() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        MemberId d = member("D");

        List<Allocation> allocations = splitter.equal(inr("1000"), List.of(a, b, c, d),
                members(a, b, c, d));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("250"), inr("250"), inr("250"), inr("250"));
    }

    @Test
    void distributesHundredBetweenThreeMembersInInputOrder() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");

        List<Allocation> allocations = splitter.equal(inr("100"), List.of(a, b, c),
                members(a, b, c));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("33.34"), inr("33.33"), inr("33.33"));
    }

    @Test
    void distributesTenPointZeroOneBetweenThreeMembers() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");

        List<Allocation> allocations = splitter.equal(inr("10.01"), List.of(a, b, c),
                members(a, b, c));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("3.34"), inr("3.34"), inr("3.33"));
    }

    @Test
    void supportsOneMemberEqualSplit() {
        MemberId a = member("A");

        List<Allocation> allocations = splitter.equal(inr("25.50"), List.of(a),
                members(a));

        assertThat(allocations).containsExactly(new Allocation(a, inr("25.50")));
    }

    @Test
    void rejectsEmptyEqualSplitMemberList() {
        assertThatThrownBy(() -> splitter.equal(inr("10"), List.of(), Set.of()))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("At least one member");
    }

    @Test
    void rejectsDuplicateEqualSplitMember() {
        MemberId a = member("A");

        assertThatThrownBy(() -> splitter.equal(inr("10"), List.of(a, a), members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Duplicate");
    }

    @Test
    void acceptsValidExactAllocations() {
        MemberId a = member("A");
        MemberId b = member("B");
        List<Allocation> expected = List.of(allocation(a, "60"), allocation(b, "40"));

        List<Allocation> actual = splitter.exact(inr("100"), expected, members(a, b));

        assertThat(actual).containsExactlyElementsOf(expected);
    }

    @Test
    void rejectsExactAllocationsExceedingTotal() {
        MemberId a = member("A");
        MemberId b = member("B");

        assertThatThrownBy(() -> splitter.exact(inr("100"),
                List.of(allocation(a, "70"), allocation(b, "40")), members(a, b)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("do not equal");
    }

    @Test
    void rejectsExactAllocationsBelowTotal() {
        MemberId a = member("A");
        MemberId b = member("B");

        assertThatThrownBy(() -> splitter.exact(inr("100"),
                List.of(allocation(a, "60"), allocation(b, "30")), members(a, b)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("do not equal");
    }

    @Test
    void rejectsNegativeExactAllocation() {
        MemberId a = member("A");

        assertThatThrownBy(() -> new Allocation(a, inr("-1")))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("negative");
    }

    @Test
    void rejectsDuplicateExactAllocation() {
        MemberId a = member("A");

        assertThatThrownBy(() -> splitter.exact(inr("10"),
                List.of(allocation(a, "5"), allocation(a, "5")), members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Duplicate");
    }

    @Test
    void splitsFiftyThirtyTwentyPercentages() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        List<PercentageAllocation> percentages = List.of(
                percentage(a, "50"),
                percentage(b, "30"),
                percentage(c, "20"));

        List<Allocation> allocations = splitter.percentage(inr("100"), percentages,
                members(a, b, c));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("50"), inr("30"), inr("20"));
    }

    @Test
    void splitsUnevenPercentages() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        List<PercentageAllocation> percentages = List.of(
                percentage(a, "25"),
                percentage(b, "35"),
                percentage(c, "40"));

        List<Allocation> allocations = splitter.percentage(inr("100"), percentages,
                members(a, b, c));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("25"), inr("35"), inr("40"));
    }

    @Test
    void rejectsPercentagesNotTotallingOneHundred() {
        MemberId a = member("A");
        MemberId b = member("B");

        assertThatThrownBy(() -> splitter.percentage(inr("100"), List.of(
                        percentage(a, "50"), percentage(b, "49")),
                members(a, b)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("exactly 100");
    }

    @Test
    void reconcilesPercentageRoundingRemainder() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");
        List<PercentageAllocation> percentages = List.of(
                percentage(a, "33.3333"),
                percentage(b, "33.3333"),
                percentage(c, "33.3334"));

        List<Allocation> allocations = splitter.percentage(inr("10.01"), percentages,
                members(a, b, c));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("3.34"), inr("3.33"), inr("3.34"));
        assertThat(allocations.stream().map(Allocation::amount)
                .reduce(Money.zero(inr("0").policy()), Money::add))
                .isEqualTo(inr("10.01"));
    }

    @Test
    void splitsOneToOneToOneShares() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");

        List<Allocation> allocations = splitter.shares(inr("100"), List.of(
                        share(a, "1"), share(b, "1"), share(c, "1")),
                members(a, b, c));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("33.34"), inr("33.33"), inr("33.33"));
    }

    @Test
    void splitsOneTwoThreeShares() {
        MemberId a = member("A");
        MemberId b = member("B");
        MemberId c = member("C");

        List<Allocation> allocations = splitter.shares(inr("100"), List.of(
                        share(a, "1"), share(b, "2"), share(c, "3")),
                members(a, b, c));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("16.67"), inr("33.33"), inr("50.00"));
    }

    @Test
    void splitsUnequalFractionalShares() {
        MemberId a = member("A");
        MemberId b = member("B");

        List<Allocation> allocations = splitter.shares(inr("10.01"), List.of(
                        share(a, "1.5"), share(b, "2.5")),
                members(a, b));

        assertThat(allocations).extracting(Allocation::amount)
                .containsExactly(inr("3.75"), inr("6.26"));
    }

    @Test
    void rejectsZeroShareWeight() {
        assertThatThrownBy(() -> new ShareWeight(BigDecimal.ZERO))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void rejectsNegativeShareWeight() {
        assertThatThrownBy(() -> new ShareWeight(new BigDecimal("-1")))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void rejectsUnknownSplitMember() {
        MemberId a = member("A");
        MemberId unknown = member("UNKNOWN");

        assertThatThrownBy(() -> splitter.equal(inr("10"), List.of(unknown), members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Unknown");
    }

    private PercentageAllocation percentage(MemberId memberId, String value) {
        return new PercentageAllocation(memberId, new Percentage(new BigDecimal(value)));
    }

    private ShareAllocation share(MemberId memberId, String value) {
        return new ShareAllocation(memberId, new ShareWeight(new BigDecimal(value)));
    }
}
