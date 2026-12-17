package com.banking;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import com.banking.exception.InsufficientBalanceException;
import com.banking.exception.InvalidAccountException;
import com.banking.model.Account;
import com.banking.model.Customer;
import com.banking.model.Transaction;

/** Banking operations supported by the application. */
public interface BankOperations {

    int createCustomer(String name, String email, String phone) throws SQLException;

    long createAccount(int customerId, String accountType) throws SQLException, InvalidAccountException;

    // Overloaded search methods
    Customer searchCustomer(int customerId) throws SQLException, InvalidAccountException;

    Customer searchCustomer(String email) throws SQLException, InvalidAccountException;

    Account searchAccount(long accountNumber) throws SQLException, InvalidAccountException;

    List<Account> getAccountsOfCustomer(int customerId) throws SQLException;

    // Overloaded deposit methods
    void deposit(long accountNumber, BigDecimal amount) throws SQLException, InvalidAccountException;

    void deposit(long accountNumber, BigDecimal amount, String reference) throws SQLException, InvalidAccountException;

    void withdraw(long accountNumber, BigDecimal amount)
            throws SQLException, InvalidAccountException, InsufficientBalanceException;

    BigDecimal checkBalance(long accountNumber) throws SQLException, InvalidAccountException;

    void transfer(long fromAccount, long toAccount, BigDecimal amount)
            throws SQLException, InvalidAccountException, InsufficientBalanceException;

    List<Transaction> getTransactionHistory(long accountNumber) throws SQLException, InvalidAccountException;
}
