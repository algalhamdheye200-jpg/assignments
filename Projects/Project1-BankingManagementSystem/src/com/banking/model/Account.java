package com.banking.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Base class for all bank accounts. Subclasses supply account-specific rules. */
public abstract class Account {

    private long accountNumber;
    private int customerId;
    private BigDecimal balance;
    private LocalDate createdDate;

    protected Account(long accountNumber, int customerId, BigDecimal balance, LocalDate createdDate) {
        this.accountNumber = accountNumber;
        this.customerId = customerId;
        this.balance = balance;
        this.createdDate = createdDate;
    }

    /** Value stored in the account_type column (Savings / Current). */
    public abstract String getAccountType();

    /** Maximum amount allowed in a single withdrawal. Overridden per account type. */
    public abstract BigDecimal getWithdrawalLimit();

    /** Factory used when rows are read from the database. */
    public static Account of(String type, long accountNumber, int customerId,
                             BigDecimal balance, LocalDate createdDate) {
        if ("Current".equalsIgnoreCase(type)) {
            return new CurrentAccount(accountNumber, customerId, balance, createdDate);
        }
        return new SavingsAccount(accountNumber, customerId, balance, createdDate);
    }

    public long getAccountNumber() { return accountNumber; }
    public void setAccountNumber(long accountNumber) { this.accountNumber = accountNumber; }

    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public LocalDate getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDate createdDate) { this.createdDate = createdDate; }

    @Override
    public String toString() {
        return String.format("Account No  : %d%nType        : %s%nBalance     : %s%nOpened on   : %s",
                accountNumber, getAccountType(), balance, createdDate);
    }
}
