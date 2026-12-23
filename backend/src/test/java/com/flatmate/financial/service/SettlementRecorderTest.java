package com.flatmate.financial.service;

import com.flatmate.financial.domain.expense.MemberId;
import com.flatmate.financial.domain.settlement.SettlementRecord;
import com.flatmate.financial.domain.settlement.SettlementStatus;
import com.flatmate.financial.exception.FinancialValidationException;
import org.junit.jupiter.api.Test;

import static com.flatmate.financial.FinancialTestSupport.inr;
import static com.flatmate.financial.FinancialTestSupport.member;
import static com.flatmate.financial.FinancialTestSupport.members;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettlementRecorderTest {

    private final SettlementRecorder recorder = new SettlementRecorder();

    @Test
    void recordsASettlementWithoutCreatingAPayment() {
        MemberId a = member("A");
        MemberId b = member("B");

        SettlementRecord record = recorder.record(b, a, inr("50"), members(a, b));

        assertThat(record.status()).isEqualTo(SettlementStatus.RECORDED);
        assertThat(record.from()).isEqualTo(b);
        assertThat(record.to()).isEqualTo(a);
        assertThat(record.amount()).isEqualTo(inr("50"));
    }

    @Test
    void rejectsZeroSettlementAmount() {
        MemberId a = member("A");
        MemberId b = member("B");

        assertThatThrownBy(() -> recorder.record(a, b, inr("0"), members(a, b)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void rejectsNegativeSettlementAmount() {
        MemberId a = member("A");
        MemberId b = member("B");

        assertThatThrownBy(() -> recorder.record(a, b, inr("-1"), members(a, b)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void rejectsSelfSettlement() {
        MemberId a = member("A");

        assertThatThrownBy(() -> recorder.record(a, a, inr("10"), members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("themselves");
    }

    @Test
    void rejectsUnknownSettlementMember() {
        MemberId a = member("A");
        MemberId unknown = member("UNKNOWN");

        assertThatThrownBy(() -> recorder.record(a, unknown, inr("10"), members(a)))
                .isInstanceOf(FinancialValidationException.class)
                .hasMessageContaining("Unknown");
    }
}
