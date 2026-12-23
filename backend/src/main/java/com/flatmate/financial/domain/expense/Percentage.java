package com.flatmate.financial.domain.expense;

import com.flatmate.financial.exception.FinancialValidationException;

import java.math.BigDecimal;
import java.util.Objects;

public record Percentage(BigDecimal value) {

    public Percentage {
        Objects.requireNonNull(value, "percentage value must not be null");
        if (value.scale() > 4) {
            throw new FinancialValidationException(
                    "Percentage precision exceeds four decimal places.");
        }
        if (value.signum() < 0 || value.compareTo(new BigDecimal("100")) > 0) {
            throw new FinancialValidationException(
                    "Percentage must be between 0 and 100.");
        }
    }
}
