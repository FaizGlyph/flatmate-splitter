package com.flatmate.financial.domain.expense;

import com.flatmate.financial.exception.FinancialValidationException;

public record MemberId(String value) implements Comparable<MemberId> {

    public MemberId {
        if (value == null || value.isBlank()) {
            throw new FinancialValidationException("Member ID must not be blank.");
        }
        if (value.length() > 64) {
            throw new FinancialValidationException("Member ID exceeds 64 characters.");
        }
    }

    @Override
    public int compareTo(MemberId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
