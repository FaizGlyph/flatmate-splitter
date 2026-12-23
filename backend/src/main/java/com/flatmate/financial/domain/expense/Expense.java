package com.flatmate.financial.domain.expense;

import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.validation.ExpenseValidator;

import java.util.List;
import java.util.Objects;

public record Expense(Money total, List<PayerContribution> payers,
                      List<Allocation> allocations, SplitMethod splitMethod) {

    public Expense {
        Objects.requireNonNull(total, "total must not be null");
        Objects.requireNonNull(payers, "payers must not be null");
        Objects.requireNonNull(allocations, "allocations must not be null");
        Objects.requireNonNull(splitMethod, "splitMethod must not be null");
        ExpenseValidator.validateExpense(total, payers, allocations, splitMethod);
        payers = List.copyOf(payers);
        allocations = List.copyOf(allocations);
    }
}
