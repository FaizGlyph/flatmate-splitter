package com.flatmate.financial.domain.expense;

import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;

import java.util.Objects;

public record Allocation(MemberId memberId, Money amount) {

    public Allocation {
        Objects.requireNonNull(memberId, "memberId must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (amount.isNegative()) {
            throw new FinancialValidationException(
                    "Allocations must not be negative.");
        }
    }
}
