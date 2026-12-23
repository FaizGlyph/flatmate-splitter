package com.flatmate.financial.domain.money;

import com.flatmate.financial.exception.FinancialValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

public final class CurrencyPolicy {

    private static final BigDecimal INR_MAX_AMOUNT = new BigDecimal("999999999999.99");

    private final Currency currency;
    private final int scale;
    private final BigDecimal maximumAmount;
    private final RoundingMode roundingMode;

    private CurrencyPolicy(Currency currency, int scale, BigDecimal maximumAmount,
                           RoundingMode roundingMode) {
        this.currency = currency;
        this.scale = scale;
        this.maximumAmount = maximumAmount;
        this.roundingMode = roundingMode;
    }

    public static CurrencyPolicy inr() {
        return of(Currency.getInstance("INR"), 2, INR_MAX_AMOUNT, RoundingMode.UNNECESSARY);
    }

    public static CurrencyPolicy of(Currency currency, int scale, BigDecimal maximumAmount,
                                    RoundingMode roundingMode) {
        Objects.requireNonNull(currency, "currency must not be null");
        Objects.requireNonNull(maximumAmount, "maximumAmount must not be null");
        Objects.requireNonNull(roundingMode, "roundingMode must not be null");
        if (scale < 0 || scale > 4) {
            throw new FinancialValidationException("Currency scale must be between 0 and 4.");
        }
        if (maximumAmount.signum() <= 0) {
            throw new FinancialValidationException("Maximum amount must be greater than zero.");
        }
        if (maximumAmount.scale() > scale) {
            throw new FinancialValidationException(
                    "Maximum amount precision exceeds the currency scale.");
        }
        if (roundingMode != RoundingMode.UNNECESSARY) {
            throw new FinancialValidationException(
                    "Money construction requires RoundingMode.UNNECESSARY.");
        }
        return new CurrencyPolicy(currency, scale, maximumAmount.setScale(scale),
                roundingMode);
    }

    public Currency currency() {
        return currency;
    }

    public String currencyCode() {
        return currency.getCurrencyCode();
    }

    public int scale() {
        return scale;
    }

    public BigDecimal maximumAmount() {
        return maximumAmount;
    }

    public RoundingMode roundingMode() {
        return roundingMode;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CurrencyPolicy that)) {
            return false;
        }
        return scale == that.scale
                && currency.equals(that.currency)
                && maximumAmount.equals(that.maximumAmount)
                && roundingMode == that.roundingMode;
    }

    @Override
    public int hashCode() {
        return Objects.hash(currency, scale, maximumAmount, roundingMode);
    }

    @Override
    public String toString() {
        return currencyCode() + " scale=" + scale;
    }
}
