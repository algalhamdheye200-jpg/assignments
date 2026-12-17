package com.banking.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SavingsAccount extends Account {

    private static final BigDecimal WITHDRAWAL_LIMIT = new BigDecimal("50000.00");

    public SavingsAccount(long accountNumber, int customerId, BigDecimal balance, LocalDate createdDate) {
        super(accountNumber, customerId, balance, createdDate);
    }

    @Override
    public String getAccountType() {
        return "Savings";
    }

    @Override
    public BigDecimal getWithdrawalLimit() {
        return WITHDRAWAL_LIMIT;
    }
}
