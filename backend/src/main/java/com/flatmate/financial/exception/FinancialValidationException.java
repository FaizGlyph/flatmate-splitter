package com.flatmate.financial.exception;

public class FinancialValidationException extends RuntimeException {

    public FinancialValidationException(String message) {
        super(message);
    }

    public FinancialValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
