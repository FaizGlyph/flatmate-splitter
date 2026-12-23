package com.flatmate.financial.domain.money;

import com.flatmate.financial.exception.FinancialValidationException;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;

public final class Money implements Comparable<Money> {

    private final CurrencyPolicy policy;
    private final BigDecimal amount;

    private Money(CurrencyPolicy policy, BigDecimal amount) {
        this.policy = policy;
        this.amount = amount;
    }

    public static Money of(CurrencyPolicy policy, BigDecimal amount) {
        Objects.requireNonNull(policy, "policy must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (amount.scale() > policy.scale()) {
            throw new FinancialValidationException(
                    "Amount has more than " + policy.scale()
                            + " decimal places for " + policy.currencyCode() + ".");
        }
        if (amount.abs().compareTo(policy.maximumAmount()) > 0) {
            throw new FinancialValidationException(
                    "Amount exceeds the maximum supported value for "
                            + policy.currencyCode() + ".");
        }
        BigDecimal normalized = amount.setScale(policy.scale(), policy.roundingMode());
        return new Money(policy, normalized);
    }

    public static Money of(CurrencyPolicy policy, String amount) {
        Objects.requireNonNull(amount, "amount must not be null");
        try {
            return of(policy, new BigDecimal(amount));
        } catch (NumberFormatException exception) {
            throw new FinancialValidationException("Amount is not a valid decimal value.",
                    exception);
        }
    }

    public static Money inr(BigDecimal amount) {
        return of(CurrencyPolicy.inr(), amount);
    }

    public static Money inr(String amount) {
        return of(CurrencyPolicy.inr(), amount);
    }

    public static Money zero(CurrencyPolicy policy) {
        return of(policy, BigDecimal.ZERO);
    }

    public static Money fromMinorUnits(CurrencyPolicy policy, BigInteger minorUnits) {
        Objects.requireNonNull(minorUnits, "minorUnits must not be null");
        return of(policy, new BigDecimal(minorUnits, policy.scale()));
    }

    public CurrencyPolicy policy() {
        return policy;
    }

    public String currencyCode() {
        return policy.currencyCode();
    }

    public BigDecimal amount() {
        return amount;
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isNegative() {
        return amount.signum() < 0;
    }

    public Money add(Money other) {
        requireSamePolicy(other);
        return of(policy, amount.add(other.amount));
    }

    public Money subtract(Money other) {
        requireSamePolicy(other);
        return of(policy, amount.subtract(other.amount));
    }

    public Money abs() {
        return of(policy, amount.abs());
    }

    public Money negate() {
        return of(policy, amount.negate());
    }

    public BigInteger minorUnits() {
        return amount.movePointRight(policy.scale()).toBigIntegerExact();
    }

    private void requireSamePolicy(Money other) {
        Objects.requireNonNull(other, "other money must not be null");
        if (!policy.equals(other.policy)) {
            throw new FinancialValidationException(
                    "Cannot operate on money with different currency policies.");
        }
    }

    @Override
    public int compareTo(Money other) {
        requireSamePolicy(other);
        return amount.compareTo(other.amount);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Money that)) {
            return false;
        }
        return policy.equals(that.policy) && amount.equals(that.amount);
    }

    @Override
    public int hashCode() {
        return Objects.hash(policy, amount);
    }

    @Override
    public String toString() {
        return currencyCode() + " " + amount.toPlainString();
    }
}
