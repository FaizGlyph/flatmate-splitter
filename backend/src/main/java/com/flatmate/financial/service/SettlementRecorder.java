package com.flatmate.financial.service;

import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.domain.settlement.SettlementRecord;
import com.flatmate.financial.domain.settlement.SettlementStatus;
import com.flatmate.financial.exception.FinancialValidationException;
import com.flatmate.financial.validation.ExpenseValidator;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public final class SettlementRecorder {

    public SettlementRecord record(MemberId from, MemberId to, Money amount,
                                   Set<MemberId> knownMembers) {
        if (from == null || to == null) {
            throw new FinancialValidationException(
                    "Settlement members must not be null.");
        }
        if (from.equals(to)) {
            throw new FinancialValidationException(
                    "A member cannot settle with themselves.");
        }
        ExpenseValidator.validateKnownMembers(knownMembers, Set.of(from, to));
        if (amount == null || !amount.isPositive()) {
            throw new FinancialValidationException(
                    "Settlement amount must be greater than zero.");
        }
        return new SettlementRecord(from, to, amount, SettlementStatus.RECORDED);
    }
}
