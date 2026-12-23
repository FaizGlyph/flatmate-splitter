package com.flatmate.financial.domain.balance;

import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;

import java.util.Objects;

public record MemberBalance(MemberId memberId, Money paid, Money allocated,
                            Money net, Money amountOwed, Money amountOwedTo) {

    public MemberBalance {
        Objects.requireNonNull(memberId, "memberId must not be null");
        Objects.requireNonNull(paid, "paid must not be null");
        Objects.requireNonNull(allocated, "allocated must not be null");
        Objects.requireNonNull(net, "net must not be null");
        Objects.requireNonNull(amountOwed, "amountOwed must not be null");
        Objects.requireNonNull(amountOwedTo, "amountOwedTo must not be null");
        if (!paid.policy().equals(allocated.policy())
                || !paid.policy().equals(net.policy())
                || !paid.policy().equals(amountOwed.policy())
                || !paid.policy().equals(amountOwedTo.policy())) {
            throw new FinancialValidationException(
                    "Member balance values must use the same currency policy.");
        }
        if (!net.equals(paid.subtract(allocated))) {
            throw new FinancialValidationException(
                    "Member net balance must equal paid minus allocated.");
        }
        Money zero = Money.zero(paid.policy());
        Money expectedOwed = net.isNegative() ? net.abs() : zero;
        Money expectedOwedTo = net.isPositive() ? net : zero;
        if (!amountOwed.equals(expectedOwed)
                || !amountOwedTo.equals(expectedOwedTo)) {
            throw new FinancialValidationException(
                    "Member owed values do not match the net balance.");
        }
    }
}
