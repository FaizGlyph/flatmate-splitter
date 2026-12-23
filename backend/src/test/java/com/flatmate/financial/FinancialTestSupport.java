package com.flatmate.financial;

import com.flatmate.financial.domain.expense.Allocation;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.PayerContribution;
import com.flatmate.financial.domain.money.CurrencyPolicy;
import com.flatmate.financial.domain.money.Money;

import java.util.Arrays;
import java.util.Set;

public final class FinancialTestSupport {

    public static final CurrencyPolicy INR = CurrencyPolicy.inr();

    private FinancialTestSupport() {
    }

    public static Money inr(String amount) {
        return Money.inr(amount);
    }

    public static MemberId member(String value) {
        return new MemberId(value);
    }

    public static Set<MemberId> members(MemberId... members) {
        return Set.of(members);
    }

    public static PayerContribution payer(MemberId memberId, String amount) {
        return new PayerContribution(memberId, inr(amount));
    }

    public static Allocation allocation(MemberId memberId, String amount) {
        return new Allocation(memberId, inr(amount));
    }
}
