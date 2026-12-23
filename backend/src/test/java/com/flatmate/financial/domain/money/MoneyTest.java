package com.flatmate.financial.domain.money;

import com.flatmate.financial.exception.FinancialValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void createsInrWithTwoDecimalPlaces() {
        Money money = Money.inr("10");

        assertThat(money.amount()).isEqualByComparingTo("10.00");
        assertThat(money.currencyCode()).isEqualTo("INR");
        assertThat(money.minorUnits()).isEqualTo(new java.math.BigInteger("1000"));
    }

    @Test
    void rejectsMoreThanTwoDecimalPlaces() {
        assertThatThrownBy(() -> Money.inr("10.001"))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("more than 2");
    }

    @Test
    void rejectsExcessiveAmount() {
        assertThatThrownBy(() -> Money.inr("1000000000000"))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("maximum");
    }

    @Test
    void rejectsInvalidDecimalText() {
        assertThatThrownBy(() -> Money.inr("not-a-number"))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("valid decimal");
    }

    @Test
    void addsAndSubtractsExactly() {
        Money result = Money.inr("10.10").add(Money.inr("0.90"))
                .subtract(Money.inr("1.00"));

        assertThat(result).isEqualTo(Money.inr("10.00"));
    }

    @Test
    void rejectsOperationsAcrossCurrencyPolicies() {
        CurrencyPolicy usd = CurrencyPolicy.of(
                java.util.Currency.getInstance("USD"),
                2,
                new BigDecimal("999999999999.99"),
                java.math.RoundingMode.UNNECESSARY);

        assertThatThrownBy(() -> Money.inr("10").add(Money.of(usd, "10")))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("different currency");
    }

    @Test
    void createsMoneyFromMinorUnits() {
        Money money = Money.fromMinorUnits(CurrencyPolicy.inr(),
                new java.math.BigInteger("1001"));

        assertThat(money).isEqualTo(Money.inr("10.01"));
    }

    @Test
    void supportsNegativeBalances() {
        Money negative = Money.inr("-10.00");

        assertThat(negative.isNegative()).isTrue();
        assertThat(negative.abs()).isEqualTo(Money.inr("10.00"));
    }
}
