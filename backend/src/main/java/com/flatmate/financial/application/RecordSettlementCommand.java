package com.flatmate.financial.application;

import java.math.BigDecimal;
import java.util.UUID;

public record RecordSettlementCommand(UUID householdId,
                                      UUID payerMembershipId,
                                      UUID recipientMembershipId,
                                      BigDecimal amount,
                                      String currency,
                                      String description) {
}
