package com.flatmate.financial.domain.expense;

import java.util.Objects;

public record ShareAllocation(MemberId memberId, ShareWeight weight) {

    public ShareAllocation {
        Objects.requireNonNull(memberId, "memberId must not be null");
        Objects.requireNonNull(weight, "weight must not be null");
    }
}
