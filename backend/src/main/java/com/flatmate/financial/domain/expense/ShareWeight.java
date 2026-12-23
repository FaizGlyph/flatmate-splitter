package com.flatmate.financial.domain.expense;

import com.flatmate.financial.exception.FinancialValidationException;

import java.math.BigDecimal;
import java.util.Objects;

public record ShareWeight(BigDecimal value) {

    private static final BigDecimal MAX_WEIGHT = new BigDecimal("1000000");

    public ShareWeight {
        Objects.requireNonNull(value, "share weight must not be null");
        if (value.scale() > 4) {
            throw new FinancialValidationException(
                    "Share weight precision exceeds four decimal places.");
        }
        if (value.signum() <= 0 || value.compareTo(MAX_WEIGHT) > 0) {
            throw new FinancialValidationException(
                    "Share weight must be greater than zero and at most 1000000.");
        }
    }
}
