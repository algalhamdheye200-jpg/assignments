package com.banking.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Transaction {

    public static final String DEPOSIT = "DEPOSIT";
    public static final String WITHDRAWAL = "WITHDRAWAL";
    public static final String TRANSFER = "TRANSFER";

    private int transactionId;
    private long accountNumber;
    private String transactionType;
    private BigDecimal amount;          // signed for TRANSFER rows: negative = debit, positive = credit
    private String transactionReference;
    private LocalDateTime transactionDate;

    public Transaction(int transactionId, long accountNumber, String transactionType,
                       BigDecimal amount, String transactionReference, LocalDateTime transactionDate) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.transactionType = transactionType;
        this.amount = amount;
        this.transactionReference = transactionReference;
        this.transactionDate = transactionDate;
    }

    public int getTransactionId() { return transactionId; }
    public void setTransactionId(int transactionId) { this.transactionId = transactionId; }

    public long getAccountNumber() { return accountNumber; }
    public void setAccountNumber(long accountNumber) { this.accountNumber = accountNumber; }

    public String getTransactionType() { return transactionType; }
    public void setTransactionType(String transactionType) { this.transactionType = transactionType; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }

    public LocalDateTime getTransactionDate() { return transactionDate; }
    public void setTransactionDate(LocalDateTime transactionDate) { this.transactionDate = transactionDate; }

    /** True when money left the account (withdrawal or transfer debit). */
    public boolean isDebit() {
        return WITHDRAWAL.equals(transactionType)
                || (TRANSFER.equals(transactionType) && amount.signum() < 0);
    }

    /** Label shown in history, e.g. TRANSFER (DEBIT). */
    public String getDisplayType() {
        if (TRANSFER.equals(transactionType)) {
            return amount.signum() < 0 ? "TRANSFER (DEBIT)" : "TRANSFER (CREDIT)";
        }
        return transactionType;
    }

    /** Amount without sign, for display and totals. */
    public BigDecimal getAbsoluteAmount() {
        return amount.abs();
    }
}
