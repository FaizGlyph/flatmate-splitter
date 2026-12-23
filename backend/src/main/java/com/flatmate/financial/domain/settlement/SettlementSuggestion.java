package com.flatmate.financial.domain.settlement;

import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;

import java.util.Objects;

public record SettlementSuggestion(MemberId from, MemberId to, Money amount) {

    public SettlementSuggestion {
        Objects.requireNonNull(from, "from member must not be null");
        Objects.requireNonNull(to, "to member must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (from.equals(to)) {
            throw new FinancialValidationException(
                    "Settlement source and destination must be different.");
        }
        if (!amount.isPositive()) {
            throw new FinancialValidationException(
                    "Settlement amount must be greater than zero.");
        }
    }
}
