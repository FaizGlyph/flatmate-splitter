package com.flatmate.expense.application;

import java.math.BigDecimal;
import java.util.UUID;

public record PayerInput(UUID membershipId, BigDecimal amount) {
}
