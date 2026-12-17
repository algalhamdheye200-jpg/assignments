package com.banking.exception;

import java.math.BigDecimal;

/** Thrown when an account does not hold enough money for a withdrawal or transfer. */
public class InsufficientBalanceException extends Exception {

    private static final long serialVersionUID = 1L;

    public InsufficientBalanceException(String message) {
        super(message);
    }

    public InsufficientBalanceException(long accountNumber, BigDecimal balance, BigDecimal requested) {
        super("Insufficient balance in account " + accountNumber
                + ". Available: " + balance + ", requested: " + requested);
    }
}
