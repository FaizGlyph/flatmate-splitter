package com.flatmate.financial.domain.expense;

import java.util.Objects;

public record PercentageAllocation(MemberId memberId, Percentage percentage) {

    public PercentageAllocation {
        Objects.requireNonNull(memberId, "memberId must not be null");
        Objects.requireNonNull(percentage, "percentage must not be null");
    }
}
