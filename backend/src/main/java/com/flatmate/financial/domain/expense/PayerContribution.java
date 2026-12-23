package com.flatmate.financial.domain.expense;

import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;

import java.util.Objects;

public record PayerContribution(MemberId memberId, Money amount) {

    public PayerContribution {
        Objects.requireNonNull(memberId, "memberId must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (!amount.isPositive()) {
            throw new FinancialValidationException(
                    "Payer contributions must be greater than zero.");
        }
    }
}
