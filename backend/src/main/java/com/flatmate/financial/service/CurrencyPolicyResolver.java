package com.flatmate.financial.service;

import com.flatmate.financial.domain.money.CurrencyPolicy;
import com.flatmate.financial.exception.FinancialValidationException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

@Component
public final class CurrencyPolicyResolver {

    public CurrencyPolicy resolve(String currencyCode) {
        if (currencyCode == null || !currencyCode.matches("[A-Za-z]{3}")) {
            throw new FinancialValidationException(
                    "Currency must be a three-letter ISO code.");
        }
        Currency currency;
        try {
            currency = Currency.getInstance(currencyCode.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new FinancialValidationException(
                    "Unknown currency: " + currencyCode, exception);
        }
        int scale = currency.getDefaultFractionDigits();
        if (scale < 0 || scale > 4) {
            throw new FinancialValidationException(
                    "Currency scale is not supported: " + currencyCode);
        }
        BigDecimal maximumAmount = new BigDecimal("999999999999")
                .add(BigDecimal.ONE.subtract(
                        BigDecimal.ONE.movePointLeft(scale)))
                .setScale(scale);
        return CurrencyPolicy.of(currency, scale, maximumAmount,
                RoundingMode.UNNECESSARY);
    }
}
