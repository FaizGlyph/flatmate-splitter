package com.flatmate.expense.application;

import com.flatmate.expense.persistence.ExpenseCategory;
import com.flatmate.financial.domain.expense.SplitMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateExpenseCommand(UUID householdId,
                                   UUID createdByMembershipId,
                                   String description,
                                   BigDecimal amount,
                                   String currency,
                                   ExpenseCategory category,
                                   LocalDate expenseDate,
                                   SplitMethod splitMethod,
                                   List<PayerInput> payers,
                                   List<AllocationInput> allocations) {
}
