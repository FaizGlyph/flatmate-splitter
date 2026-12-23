package com.flatmate.expense.application;

import java.math.BigDecimal;
import java.util.UUID;

public record AllocationInput(UUID membershipId, BigDecimal amount,
                              BigDecimal percentage, BigDecimal shareWeight) {
}
