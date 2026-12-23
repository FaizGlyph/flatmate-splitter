package com.flatmate.financial.service;

import com.flatmate.financial.domain.expense.Allocation;
import com.flatmate.financial.domain.expense.Expense;
import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.expense.PayerContribution;
import com.flatmate.financial.domain.expense.SplitMethod;
import com.flatmate.financial.domain.money.Money;
import com.flatmate.financial.exception.FinancialValidationException;
import com.flatmate.financial.validation.ExpenseValidator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
public final class ExpenseFactory {

    public Expense create(Money total, List<PayerContribution> payers,
                          List<Allocation> allocations, SplitMethod splitMethod,
                          Set<MemberId> knownMembers) {
        List<MemberId> referencedMembers = new ArrayList<>();
        if (payers != null) {
            payers.forEach(payer -> {
                if (payer == null) {
                    throw new FinancialValidationException(
                            "Payer contributions must not contain null values.");
                }
                referencedMembers.add(payer.memberId());
            });
        }
        if (allocations != null) {
            allocations.forEach(allocation -> {
                if (allocation == null) {
                    throw new FinancialValidationException(
                            "Allocations must not contain null values.");
                }
                referencedMembers.add(allocation.memberId());
            });
        }
        ExpenseValidator.validateKnownMembers(knownMembers, referencedMembers);
        return new Expense(total, payers, allocations, splitMethod);
    }
}
